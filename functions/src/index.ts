import * as crypto from "node:crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth, DecodedIdToken } from "firebase-admin/auth";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { getStorage } from "firebase-admin/storage";
import { logger } from "firebase-functions";
import { onDocumentCreated, onDocumentDeleted } from "firebase-functions/v2/firestore";
import { onRequest } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";

initializeApp();

const REGION = "asia-south1";
const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-pgbookin-a81ac7f5-b092-4de1-a2cf-4a959caebd7c";
const BOOTSTRAP_ADMIN_EMAIL =
  process.env.BOOTSTRAP_ADMIN_EMAIL || "sr8705589@gmail.com";

const db = getFirestore(DATABASE_ID);

function setCors(res: { set: (k: string, v: string) => void }): void {
  res.set("Access-Control-Allow-Origin", "*");
  res.set("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
}

async function requireAuthUser(req: {
  headers: { authorization?: string };
}): Promise<DecodedIdToken> {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    throw new Error("UNAUTHENTICATED: Missing Bearer Firebase ID token.");
  }
  const token = header.slice("Bearer ".length).trim();
  if (!token) {
    throw new Error("UNAUTHENTICATED: Empty Firebase ID token.");
  }
  return await getAuth().verifyIdToken(token);
}

async function requireAdminUser(req: {
  headers: { authorization?: string };
}): Promise<DecodedIdToken> {
  const decoded = await requireAuthUser(req);
  if (
    decoded.email &&
    decoded.email.toLowerCase() === BOOTSTRAP_ADMIN_EMAIL.toLowerCase() &&
    decoded.email_verified === true
  ) {
    return decoded;
  }
  const adminDoc = await db.collection("admins").doc(decoded.uid).get();
  if (!adminDoc.exists) {
    throw new Error("FORBIDDEN: Admin privileges required.");
  }
  return decoded;
}

function getRazorpayCredentials(): { keyId: string; keySecret: string } {
  const keyId = process.env.RAZORPAY_KEY_ID?.trim() || "";
  const keySecret = process.env.RAZORPAY_KEY_SECRET?.trim() || "";
  if (!keyId || !keySecret || keySecret.startsWith("replace_with_")) {
    throw new Error(
      "CONFIG_ERROR: Razorpay server credentials are not configured on Cloud Functions."
    );
  }
  return { keyId, keySecret };
}

function safeTimingEqualHex(expectedHex: string, actualHex: string): boolean {
  const a = Buffer.from(expectedHex, "utf8");
  const b = Buffer.from(actualHex, "utf8");
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

async function finalizeConfirmedBooking(params: {
  bookingId: string;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  method: string;
}): Promise<{ paymentDocId: string; alreadyConfirmed: boolean }> {
  const { bookingId, razorpayOrderId, razorpayPaymentId, method } = params;
  const bookingRef = db.collection("bookings").doc(bookingId);
  const paymentRef = db.collection("payments").doc();
  const commissionRef = db.collection("commissionRecords").doc();
  const tenantNotifRef = db.collection("notifications").doc();
  const ownerNotifRef = db.collection("notifications").doc();
  const configRef = db.collection("platformConfig").doc("settings");

  return await db.runTransaction(async (tx) => {
    const bookingSnap = await tx.get(bookingRef);
    if (!bookingSnap.exists) {
      throw new Error(`NOT_FOUND: Booking ${bookingId} does not exist.`);
    }
    const booking = bookingSnap.data()!;
    if (booking.status === "CONFIRMED") {
      return {
        paymentDocId: String(booking.paymentId || ""),
        alreadyConfirmed: true,
      };
    }
    if (
      booking.status !== "AWAITING_PAYMENT" &&
      booking.status !== "APPROVED_AWAITING_PAYMENT"
    ) {
      throw new Error(
        `INVALID_STATE: Booking status ${booking.status} cannot be confirmed.`
      );
    }

    const propRef = db.collection("properties").doc(String(booking.propertyId));
    const bedRef = propRef.collection("beds").doc(String(booking.bedId));
    const [bedSnap, propSnap, configSnap] = await Promise.all([
      tx.get(bedRef),
      tx.get(propRef),
      tx.get(configRef),
    ]);

    if (!bedSnap.exists) {
      throw new Error("NOT_FOUND: Assigned bed does not exist.");
    }
    const bed = bedSnap.data()!;
    if (bed.status !== "RESERVED" || bed.reservedByUserId !== booking.tenantId) {
      throw new Error("CONFLICT: Bed hold is no longer owned by this tenant.");
    }

    const totalAmount = Number(booking.totalAmount || 0);
    const commissionPercent = Math.min(
      50,
      Math.max(0, Number(configSnap.data()?.commissionPercent ?? 10))
    );
    const commissionAmount = Math.floor((totalAmount * commissionPercent) / 100);
    const ownerNetAmount = Math.max(0, totalAmount - commissionAmount);
    const propAvail = Number(propSnap.data()?.availableBeds ?? 0);

    tx.update(bedRef, {
      status: "OCCUPIED",
      reservedByUserId: null,
      reservationExpiresAt: null,
      updatedAt: FieldValue.serverTimestamp(),
    });

    if (propAvail > 0) {
      tx.update(propRef, {
        availableBeds: propAvail - 1,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    tx.update(bookingRef, {
      status: "CONFIRMED",
      paymentId: paymentRef.id,
      razorpayOrderId,
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(paymentRef, {
      bookingId,
      propertyId: booking.propertyId,
      tenantId: booking.tenantId,
      ownerId: booking.ownerId,
      amount: totalAmount,
      method: method.slice(0, 40) || "Razorpay",
      razorpayOrderId,
      razorpayPaymentId,
      verificationStatus: "VERIFIED",
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(commissionRef, {
      bookingId,
      paymentId: paymentRef.id,
      propertyId: booking.propertyId,
      propertyName: String(booking.propertyName || "").slice(0, 120),
      ownerId: booking.ownerId,
      tenantId: booking.tenantId,
      grossAmount: totalAmount,
      commissionPercent,
      commissionAmount,
      ownerNetAmount,
      settlementStatus: "UNSETTLED",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(tenantNotifRef, {
      userId: booking.tenantId,
      senderId: booking.tenantId,
      title: "Booking Confirmed!",
      message: `Bed ${booking.bedCode} at ${booking.propertyName} is confirmed. Receipt: ${razorpayPaymentId}`,
      type: "PAYMENT",
      read: false,
      relatedId: bookingId,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(ownerNotifRef, {
      userId: booking.ownerId,
      senderId: booking.tenantId,
      title: "Payment Received & Bed Booked",
      message: `${booking.tenantName} confirmed Bed ${booking.bedCode} (${booking.propertyName}).`,
      type: "PAYMENT",
      read: false,
      relatedId: bookingId,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { paymentDocId: paymentRef.id, alreadyConfirmed: false };
  });
}

/**
 * Creates a server-verified Razorpay Order for an active bed hold.
 */
export const createRazorpayOrder = onRequest(
  { region: REGION },
  async (req, res) => {
    setCors(res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    try {
      const user = await requireAuthUser(req);
      const bookingId = String(req.body?.bookingId || "").trim();
      if (!bookingId) {
        res.status(400).json({ error: "bookingId is required" });
        return;
      }

      const bookingRef = db.collection("bookings").doc(bookingId);
      const bookingSnap = await bookingRef.get();
      if (!bookingSnap.exists) {
        res.status(404).json({ error: "Booking not found" });
        return;
      }
      const booking = bookingSnap.data()!;
      if (booking.tenantId !== user.uid) {
        res.status(403).json({ error: "Unauthorized booking access" });
        return;
      }
      if (
        booking.status !== "AWAITING_PAYMENT" &&
        booking.status !== "APPROVED_AWAITING_PAYMENT"
      ) {
        res.status(409).json({ error: "Booking is not awaiting payment" });
        return;
      }

      const exp = booking.reservationExpiresAt as Timestamp | undefined;
      if (exp && exp.toMillis() < Date.now()) {
        res.status(410).json({ error: "Reservation hold expired" });
        return;
      }

      const bedSnap = await db
        .collection("properties")
        .doc(String(booking.propertyId))
        .collection("beds")
        .doc(String(booking.bedId))
        .get();
      const bed = bedSnap.data();
      if (!bed || bed.status !== "RESERVED" || bed.reservedByUserId !== user.uid) {
        res.status(409).json({ error: "Bed hold is no longer active for your account" });
        return;
      }

      const amountInr = Number(booking.totalAmount || 0);
      if (amountInr < 1) {
        res.status(400).json({ error: "Invalid booking payable amount" });
        return;
      }
      const amountPaise = Math.round(amountInr * 100);
      const { keyId, keySecret } = getRazorpayCredentials();

      const authHeader = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
      const rzpResponse = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        headers: {
          Authorization: `Basic ${authHeader}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          amount: amountPaise,
          currency: "INR",
          receipt: bookingId.slice(0, 40),
          notes: {
            bookingId,
            propertyId: String(booking.propertyId),
            bedId: String(booking.bedId),
            tenantId: user.uid,
          },
        }),
      });

      const orderJson = (await rzpResponse.json()) as {
        id?: string;
        amount?: number;
        currency?: string;
        error?: { description?: string };
      };
      if (!rzpResponse.ok || !orderJson.id) {
        throw new Error(
          orderJson.error?.description || "Failed to create Razorpay order"
        );
      }

      await bookingRef.update({
        razorpayOrderId: orderJson.id,
        updatedAt: FieldValue.serverTimestamp(),
      });

      res.status(200).json({
        orderId: orderJson.id,
        amountPaise: orderJson.amount || amountPaise,
        currency: orderJson.currency || "INR",
        keyId,
        propertyName: String(booking.propertyName || "PG Booking"),
        description: `Room ${booking.roomNumber} • Bed ${booking.bedCode}`,
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Order creation error";
      const code = message.startsWith("UNAUTHENTICATED")
        ? 401
        : message.startsWith("FORBIDDEN")
          ? 403
          : 500;
      logger.error("createRazorpayOrder failed", err);
      res.status(code).json({ error: message });
    }
  }
);

/**
 * Verifies Razorpay checkout signature via HMAC-SHA256 and confirms the booking atomically.
 */
export const verifyRazorpayPayment = onRequest(
  { region: REGION },
  async (req, res) => {
    setCors(res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    try {
      const user = await requireAuthUser(req);
      const bookingId = String(req.body?.bookingId || "").trim();
      const razorpayOrderId = String(req.body?.razorpayOrderId || "").trim();
      const razorpayPaymentId = String(req.body?.razorpayPaymentId || "").trim();
      const razorpaySignature = String(req.body?.razorpaySignature || "").trim();
      const method = String(req.body?.method || "Razorpay").trim();

      if (
        !bookingId ||
        !razorpayOrderId ||
        !razorpayPaymentId ||
        !razorpaySignature
      ) {
        res.status(400).json({ error: "Missing required Razorpay verification fields" });
        return;
      }

      const bookingSnap = await db.collection("bookings").doc(bookingId).get();
      if (!bookingSnap.exists) {
        res.status(404).json({ error: "Booking not found" });
        return;
      }
      const booking = bookingSnap.data()!;
      if (booking.tenantId !== user.uid) {
        res.status(403).json({ error: "Unauthorized verification request" });
        return;
      }
      if (booking.razorpayOrderId && booking.razorpayOrderId !== razorpayOrderId) {
        res.status(400).json({ error: "Order ID mismatch for booking" });
        return;
      }

      const { keySecret } = getRazorpayCredentials();
      const expectedSig = crypto
        .createHmac("sha256", keySecret)
        .update(`${razorpayOrderId}|${razorpayPaymentId}`)
        .digest("hex");

      if (!safeTimingEqualHex(expectedSig, razorpaySignature)) {
        res.status(400).json({ error: "Invalid Razorpay payment signature" });
        return;
      }

      const result = await finalizeConfirmedBooking({
        bookingId,
        razorpayOrderId,
        razorpayPaymentId,
        method,
      });

      res.status(200).json({
        verified: true,
        paymentDocId: result.paymentDocId,
        razorpayPaymentId,
        alreadyConfirmed: result.alreadyConfirmed,
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Payment verification failed";
      const code = message.startsWith("UNAUTHENTICATED") ? 401 : 500;
      logger.error("verifyRazorpayPayment failed", err);
      res.status(code).json({ error: message });
    }
  }
);

/**
 * Razorpay server-to-server webhook for payment.captured & refund.processed reconciliation.
 */
export const razorpayWebhook = onRequest(
  { region: REGION },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).send("Method not allowed");
      return;
    }
    try {
      const webhookSecret = process.env.RAZORPAY_WEBHOOK_SECRET?.trim() || "";
      if (!webhookSecret || webhookSecret.startsWith("replace_with_")) {
        res.status(500).send("Webhook secret not configured");
        return;
      }
      const signature = String(req.headers["x-razorpay-signature"] || "");
      const rawBody = req.rawBody;
      if (!signature || !rawBody) {
        res.status(400).send("Missing signature or payload");
        return;
      }
      const expected = crypto
        .createHmac("sha256", webhookSecret)
        .update(rawBody)
        .digest("hex");
      if (!safeTimingEqualHex(expected, signature)) {
        res.status(400).send("Invalid webhook signature");
        return;
      }

      const event = req.body?.event;
      if (event === "payment.captured") {
        const entity = req.body?.payload?.payment?.entity;
        const bookingId = String(entity?.notes?.bookingId || "").trim();
        const orderId = String(entity?.order_id || "").trim();
        const paymentId = String(entity?.id || "").trim();
        const method = String(entity?.method || "Razorpay").toUpperCase();
        if (bookingId && orderId && paymentId) {
          await finalizeConfirmedBooking({
            bookingId,
            razorpayOrderId: orderId,
            razorpayPaymentId: paymentId,
            method,
          });
        }
      }
      res.status(200).json({ received: true });
    } catch (err) {
      logger.error("razorpayWebhook failed", err);
      res.status(500).json({ error: "Webhook processing failed" });
    }
  }
);

/**
 * Admin endpoint to issue a real Razorpay Refund (if paid via Razorpay) and release the bed atomically.
 */
export const processRazorpayRefund = onRequest(
  { region: REGION },
  async (req, res) => {
    setCors(res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    try {
      const admin = await requireAdminUser(req);
      const bookingId = String(req.body?.bookingId || "").trim();
      if (!bookingId) {
        res.status(400).json({ error: "bookingId is required" });
        return;
      }

      const bookingRef = db.collection("bookings").doc(bookingId);
      const bookingSnap = await bookingRef.get();
      if (!bookingSnap.exists) {
        res.status(404).json({ error: "Booking not found" });
        return;
      }
      const booking = bookingSnap.data()!;
      const paymentDocId = String(booking.paymentId || "").trim();
      let refundRefId = "LOCAL_REFUND";

      if (paymentDocId) {
        const paymentSnap = await db.collection("payments").doc(paymentDocId).get();
        const payment = paymentSnap.data();
        const rzpPaymentId = String(payment?.razorpayPaymentId || "");
        if (
          rzpPaymentId.startsWith("pay_") &&
          process.env.RAZORPAY_KEY_ID &&
          process.env.RAZORPAY_KEY_SECRET &&
          !process.env.RAZORPAY_KEY_SECRET.startsWith("replace_with_")
        ) {
          const { keyId, keySecret } = getRazorpayCredentials();
          const authHeader = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
          const resp = await fetch(
            `https://api.razorpay.com/v1/payments/${encodeURIComponent(rzpPaymentId)}/refund`,
            {
              method: "POST",
              headers: {
                Authorization: `Basic ${authHeader}`,
                "Content-Type": "application/json",
              },
              body: JSON.stringify({
                amount: Math.round(Number(booking.totalAmount || 0) * 100),
                notes: { bookingId, adminUid: admin.uid },
              }),
            }
          );
          const refundJson = (await resp.json()) as { id?: string; error?: { description?: string } };
          if (!resp.ok || !refundJson.id) {
            throw new Error(refundJson.error?.description || "Razorpay refund API failed");
          }
          refundRefId = refundJson.id;
        }
      }

      const propRef = db.collection("properties").doc(String(booking.propertyId));
      const bedRef = propRef.collection("beds").doc(String(booking.bedId));

      await db.runTransaction(async (tx) => {
        const [bSnap, pSnap, bedSnap] = await Promise.all([
          tx.get(bookingRef),
          tx.get(propRef),
          tx.get(bedRef),
        ]);
        const cur = bSnap.data();
        if (!cur || (cur.status !== "REFUND_REQUESTED" && cur.status !== "CONFIRMED")) {
          throw new Error("Booking is not eligible for refund");
        }
        tx.update(bookingRef, {
          status: "REFUNDED",
          updatedAt: FieldValue.serverTimestamp(),
        });
        if (paymentDocId) {
          tx.update(db.collection("payments").doc(paymentDocId), {
            verificationStatus: "REFUNDED",
          });
        }
        if (bedSnap.exists && bedSnap.data()?.status === "OCCUPIED") {
          tx.update(bedRef, {
            status: "AVAILABLE",
            reservedByUserId: null,
            reservationExpiresAt: null,
            updatedAt: FieldValue.serverTimestamp(),
          });
          if (pSnap.exists) {
            const avail = Number(pSnap.data()?.availableBeds ?? 0);
            const total = Number(pSnap.data()?.totalBeds ?? avail + 1);
            tx.update(propRef, {
              availableBeds: Math.min(total, avail + 1),
              updatedAt: FieldValue.serverTimestamp(),
            });
          }
        }
        tx.set(db.collection("notifications").doc(), {
          userId: cur.tenantId,
          senderId: admin.uid,
          title: "Refund Approved",
          message: `Refund of ₹${cur.totalAmount} for ${cur.propertyName} processed (${refundRefId}).`,
          type: "PAYMENT",
          read: false,
          relatedId: bookingId,
          createdAt: FieldValue.serverTimestamp(),
        });
        tx.set(db.collection("notifications").doc(), {
          userId: cur.ownerId,
          senderId: admin.uid,
          title: "Booking Refunded & Bed Released",
          message: `Refund completed for Bed ${cur.bedCode} (${cur.propertyName}).`,
          type: "PAYMENT",
          read: false,
          relatedId: bookingId,
          createdAt: FieldValue.serverTimestamp(),
        });
      });

      res.status(200).json({ refunded: true, refundRefId });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Refund failed";
      const code = message.startsWith("UNAUTHENTICATED")
        ? 401
        : message.startsWith("FORBIDDEN")
          ? 403
          : 500;
      logger.error("processRazorpayRefund failed", err);
      res.status(code).json({ error: message });
    }
  }
);

/**
 * Admin endpoint to settle owner payouts and mark requested commission records settled.
 */
export const settleOwnerPayout = onRequest(
  { region: REGION },
  async (req, res) => {
    setCors(res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    try {
      const admin = await requireAdminUser(req);
      const payoutId = String(req.body?.payoutId || "").trim();
      const referenceNote = String(req.body?.referenceNote || "UTR-VERIFIED").trim().slice(0, 120);
      if (!payoutId) {
        res.status(400).json({ error: "payoutId is required" });
        return;
      }

      const payoutRef = db.collection("payoutRecords").doc(payoutId);
      const payoutSnap = await payoutRef.get();
      if (!payoutSnap.exists) {
        res.status(404).json({ error: "Payout record not found" });
        return;
      }
      const payout = payoutSnap.data()!;
      const ownerId = String(payout.ownerId);

      const commSnap = await db
        .collection("commissionRecords")
        .where("ownerId", "==", ownerId)
        .where("settlementStatus", "==", "REQUESTED")
        .get();

      const batch = db.batch();
      batch.update(payoutRef, {
        status: "SETTLED",
        referenceNote: referenceNote || "UTR-VERIFIED",
        updatedAt: FieldValue.serverTimestamp(),
      });
      commSnap.docs.forEach((doc) => {
        batch.update(doc.reference, {
          settlementStatus: "SETTLED",
          updatedAt: FieldValue.serverTimestamp(),
        });
      });
      batch.set(db.collection("notifications").doc(), {
        userId: ownerId,
        senderId: admin.uid,
        title: "Payout Settled",
        message: `Settlement of ₹${payout.amount} to ${payout.upiId} completed (${referenceNote}).`,
        type: "PAYMENT",
        read: false,
        relatedId: payoutId,
        createdAt: FieldValue.serverTimestamp(),
      });
      await batch.commit();

      res.status(200).json({ settled: true, payoutId, settledCount: commSnap.size });
    } catch (err) {
      const message = err instanceof Error ? err.message : "Payout settlement failed";
      const code = message.startsWith("UNAUTHENTICATED")
        ? 401
        : message.startsWith("FORBIDDEN")
          ? 403
          : 500;
      logger.error("settleOwnerPayout failed", err);
      res.status(code).json({ error: message });
    }
  }
);

/**
 * Scheduled job every 5 minutes to release expired unpaid bed holds and mark stale bookings EXPIRED.
 */
export const expireStaleReservations = onSchedule(
  { schedule: "every 5 minutes", region: REGION },
  async () => {
    const now = Timestamp.now();

    // 1. Release expired RESERVED beds across all properties
    const expiredBedsSnap = await db
      .collectionGroup("beds")
      .where("status", "==", "RESERVED")
      .where("reservationExpiresAt", "<", now)
      .limit(200)
      .get();

    const bedBatch = db.batch();
    expiredBedsSnap.docs.forEach((doc) => {
      bedBatch.update(doc.reference, {
        status: "AVAILABLE",
        reservedByUserId: null,
        reservationExpiresAt: null,
        updatedAt: FieldValue.serverTimestamp(),
      });
    });
    if (!expiredBedsSnap.empty) {
      await bedBatch.commit();
    }

    // 2. Expire awaiting-payment bookings past deadline and notify tenants
    const staleInstantSnap = await db
      .collection("bookings")
      .where("status", "==", "AWAITING_PAYMENT")
      .where("reservationExpiresAt", "<", now)
      .limit(100)
      .get();

    const staleApprovedSnap = await db
      .collection("bookings")
      .where("status", "==", "APPROVED_AWAITING_PAYMENT")
      .where("reservationExpiresAt", "<", now)
      .limit(100)
      .get();

    const staleDocs = [...staleInstantSnap.docs, ...staleApprovedSnap.docs];
    if (staleDocs.length > 0) {
      const bookingBatch = db.batch();
      staleDocs.forEach((doc) => {
        const data = doc.data();
        bookingBatch.update(doc.reference, {
          status: "EXPIRED",
          updatedAt: FieldValue.serverTimestamp(),
        });
        bookingBatch.set(db.collection("notifications").doc(), {
          userId: data.tenantId,
          senderId: "system",
          title: "Reservation Hold Expired",
          message: `Your payment hold for ${data.propertyName} (Bed ${data.bedCode}) expired and the bed was released.`,
          type: "BOOKING",
          read: false,
          relatedId: doc.id,
          createdAt: FieldValue.serverTimestamp(),
        });
      });
      await bookingBatch.commit();
    }

    logger.info("expireStaleReservations completed", {
      releasedBeds: expiredBedsSnap.size,
      expiredBookings: staleDocs.length,
    });
  }
);

/**
 * Dispatches real FCM push notifications whenever an in-app notification document is created.
 */
export const sendPushOnNotification = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const userId = String(data.userId || "").trim();
    if (!userId) return;

    const userSnap = await db.collection("users").doc(userId).get();
    const fcmToken = userSnap.data()?.fcmToken;
    if (!fcmToken || typeof fcmToken !== "string" || !fcmToken.trim()) {
      return;
    }

    try {
      await getMessaging().send({
        token: fcmToken,
        notification: {
          title: String(data.title || "PG Booking Update"),
          body: String(data.message || "You have a new update."),
        },
        data: {
          notificationId: event.params.notificationId,
          type: String(data.type || "SYSTEM"),
          relatedId: String(data.relatedId || ""),
        },
        android: {
          priority: "high",
          notification: {
            channelId: "pg_marketplace_updates",
          },
        },
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      logger.warn("FCM push delivery error", { userId, msg });
      if (
        msg.includes("registration-token-not-registered") ||
        msg.includes("invalid-registration-token")
      ) {
        await db.collection("users").doc(userId).update({
          fcmToken: null,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }
  }
);

/**
 * Cleans up Firestore /media documents and Cloud Storage objects when a property is deleted.
 */
export const cleanupMediaOnPropertyDelete = onDocumentDeleted(
  {
    document: "properties/{propertyId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || !Array.isArray(data.imageKeys)) return;
    const keys: string[] = data.imageKeys.filter(
      (k: unknown): k is string => typeof k === "string"
    );

    const bucket = getStorage().bucket();
    for (const key of keys) {
      if (key.startsWith("media:")) {
        const mediaId = key.slice("media:".length).trim();
        if (mediaId) {
          await db.collection("media").doc(mediaId).delete().catch(() => {});
        }
      } else if (key.includes("/o/pg_media%2F")) {
        const match = key.match(/\/o\/([^?]+)/);
        if (match && match[1]) {
          const objectPath = decodeURIComponent(match[1]);
          await bucket.file(objectPath).delete({ ignoreNotFound: true }).catch(() => {});
        }
      }
    }
  }
);
