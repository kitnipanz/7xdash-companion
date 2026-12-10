package com.kooo.evcam.share;

/**
 * Static PromptPay QR payload (EMVCo merchant-presented QR, Thai PromptPay profile).
 *
 * <p>No amount: the payer types it in their banking app. Checked against the
 * dtinth/promptpay-qr reference payloads in PromptPayTest.</p>
 */
public final class PromptPay {

    /** The project's PromptPay account. One place to change it. */
    public static final String SUPPORT_PHONE = "0823248317";

    private static final String AID = "A000000677010111";

    private PromptPay() {
    }

    /** Static PromptPay payload for a Thai mobile number (08x-xxx-xxxx), with no amount. */
    public static String payload(String phone) {
        String body = field("00", "01")          // payload format indicator
                + field("01", "11")              // static QR (reusable)
                + field("29", field("00", AID) + field("01", mobile(phone)))
                + field("58", "TH")
                + field("53", "764")             // THB
                + "6304";
        return body + crc16(body);
    }

    /** 0823248317 -> 0066823248317. */
    static String mobile(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (!digits.matches("0\\d{9}")) {
            throw new IllegalArgumentException("Not a Thai mobile number: " + phone);
        }
        return "0066" + digits.substring(1);
    }

    /** CRC-16/CCITT-FALSE: poly 0x1021, init 0xFFFF. Four upper-case hex digits. */
    static String crc16(String text) {
        int crc = 0xFFFF;
        for (int i = 0; i < text.length(); i++) {
            crc ^= (text.charAt(i) & 0xFF) << 8;
            for (int b = 0; b < 8; b++) {
                crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
                crc &= 0xFFFF;
            }
        }
        return String.format(java.util.Locale.ROOT, "%04X", crc);
    }


    private static String field(String tag, String value) {
        return tag + String.format(java.util.Locale.ROOT, "%02d", value.length()) + value;
    }
}
