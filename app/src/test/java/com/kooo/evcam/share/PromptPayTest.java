package com.kooo.evcam.share;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PromptPayTest {

    @Test
    public void crcCheckValue() {
        assertEquals("29B1", PromptPay.crc16("123456789"));
    }

    /** Expected strings from the dtinth/promptpay-qr test suite. */
    @Test
    public void matchesReferencePayloads() {
        assertEquals("00020101021129370016A000000677010111011300668012345675802TH530376463046197",
                PromptPay.payload("0801234567"));
        assertEquals("00020101021129370016A000000677010111011300668012345675802TH530376463046197",
                PromptPay.payload("080-123-4567"));
        assertEquals("00020101021129370016A000000677010111011300668912345675802TH5303764630429C1",
                PromptPay.payload("0891234567"));
    }

    @Test
    public void projectAccount() {
        assertEquals("0066823248317", PromptPay.mobile(PromptPay.SUPPORT_PHONE));
        assertEquals("00020101021129370016A000000677010111011300668232483175802TH53037646304BAA8",
                PromptPay.payload(PromptPay.SUPPORT_PHONE));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonMobile() {
        PromptPay.payload("12345");
    }
}
