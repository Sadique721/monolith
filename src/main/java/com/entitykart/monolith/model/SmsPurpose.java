package com.entitykart.monolith.model;

/**
 * Classifies SMS intent to enforce strict routing policies:
 * - OTP & WELCOME: Eligible for secondary Twilio fallback if Jio SIM is offline.
 * - TRANSACTIONAL (Orders, Payments, Shipping, Delivery, Cancellation, Refund):
 *   STRICTLY routed to Jio SIM / Simulation (Twilio is 100% blocked to prevent charges).
 */
public enum SmsPurpose {
    OTP,
    WELCOME,
    TRANSACTIONAL
}
