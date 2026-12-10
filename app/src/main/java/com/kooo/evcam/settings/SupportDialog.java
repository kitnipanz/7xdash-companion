package com.kooo.evcam.settings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.kooo.evcam.R;
import com.kooo.evcam.share.PromptPay;
import com.kooo.evcam.share.QrCode;

/** "Support 7xDash": a PromptPay QR the passenger scans with a Thai banking app. Drawn locally (ZXing). */
public final class SupportDialog {

    private SupportDialog() {
    }

    public static void show(Context context) {
        show(context, false);
    }

    /** @param auto the timed prompt (SupportPrompt): adds "Don't show again". */
    public static void show(Context context, boolean auto) {
        float dp = context.getResources().getDisplayMetrics().density;
        int pad = Math.round(24 * dp);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(pad, Math.round(8 * dp), pad, 0);

        root.addView(text(context, context.getString(R.string.support_thanks), 18, false));

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Math.round(16 * dp);
        cardLp.bottomMargin = Math.round(4 * dp);
        root.addView(card(context, dp), cardLp);

        com.google.android.material.dialog.MaterialAlertDialogBuilder builder =
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(
                        context, R.style.Theme_Cam_MaterialAlertDialog)
                        .setTitle(R.string.support_title)
                        .setView(root)
                        .setPositiveButton(R.string.action_close, null);
        if (auto) {
            builder.setNegativeButton(R.string.support_never, (d, w) -> SupportPrompt.optOut(context));
        }
        com.kooo.evcam.ui.CamDialogs.show(builder);
    }

    // The card is a payment slip: white and navy in day and night alike; only the dialog around it themes
    private static final int NAVY = 0xFF1B3A5C;
    private static final int CARD_BORDER = 0xFFD5DCE4;

    /**
     * A Thai QR Payment / PromptPay lookalike drawn with shapes and text (no logo images): navy header,
     * "PromptPay" badge, the QR untouched (black on white, quiet zone kept), then "พร้อมเพย์ · PromptPay".
     */
    private static View card(Context context, float dp) {
        int cardWidth = Math.round(320 * dp);
        int radius = Math.round(20 * dp);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(radius);
        cardBg.setStroke(Math.max(1, Math.round(dp)), CARD_BORDER);
        card.setBackground(cardBg);
        card.setElevation(3 * dp);
        card.setPadding(0, 0, 0, Math.round(16 * dp));

        // 1. Navy header band, top corners rounded to match the card
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER);
        GradientDrawable headerBg = new GradientDrawable();
        headerBg.setColor(NAVY);
        headerBg.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        header.setBackground(headerBg);
        int hp = Math.round(12 * dp);
        header.setPadding(hp, hp, hp, hp);
        header.addView(glyph(context, dp));
        TextView title = label(context, context.getString(R.string.support_card_header), 16, Color.WHITE, true);
        title.setLineSpacing(0, 0.95f);
        title.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.leftMargin = Math.round(10 * dp);
        header.addView(title, titleLp);
        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. PromptPay badge: "Prompt" white on navy, then "Pay" navy on white, inside a 1dp navy frame
        LinearLayout badge = new LinearLayout(context);
        badge.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(Color.WHITE);
        badgeBg.setStroke(Math.max(1, Math.round(dp)), NAVY);
        badgeBg.setCornerRadius(2 * dp);
        badge.setBackground(badgeBg);
        int bw = Math.max(1, Math.round(dp));
        badge.setPadding(bw, bw, bw, bw);
        TextView prompt = label(context, context.getString(R.string.support_card_prompt), 15, Color.WHITE, true);
        prompt.setBackgroundColor(NAVY);
        prompt.setGravity(Gravity.CENTER);
        prompt.setPadding(Math.round(6 * dp), 0, Math.round(4 * dp), 0);
        badge.addView(prompt, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout payBox = new LinearLayout(context);
        payBox.setOrientation(LinearLayout.VERTICAL);
        payBox.setGravity(Gravity.CENTER_HORIZONTAL);
        payBox.setPadding(Math.round(4 * dp), 0, Math.round(6 * dp), 0);
        TextView payTh = label(context, context.getString(R.string.support_card_pay_th), 7, NAVY, false);
        payTh.setIncludeFontPadding(false);
        payBox.addView(payTh);
        TextView pay = label(context, context.getString(R.string.support_card_pay), 15, NAVY, true);
        pay.setIncludeFontPadding(false);
        payBox.addView(pay);
        badge.addView(payBox);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.topMargin = Math.round(14 * dp);
        card.addView(badge, badgeLp);

        // 3. The QR as it was: black on white, QrCode's own quiet zone; not recoloured or covered
        int qrPx = Math.round(240 * dp);
        Bitmap qr = QrCode.encode(PromptPay.payload(PromptPay.SUPPORT_PHONE), qrPx);
        ImageView image = new ImageView(context);
        image.setBackgroundColor(Color.WHITE);
        if (qr != null) {
            image.setImageBitmap(qr);
        }
        image.setContentDescription(context.getString(R.string.support_qr_desc));
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(qrPx, qrPx);
        qrLp.topMargin = Math.round(8 * dp);
        card.addView(image, qrLp);

        // 4. Just say it is PromptPay: no name or number (the payer's bank app shows the rest)
        card.addView(label(context, context.getString(R.string.support_card_line), 18, NAVY, true));

        FrameLayout holder = new FrameLayout(context);
        // room for the shadow; the card keeps its own width on a wide car dialog
        int sp = Math.round(4 * dp);
        holder.setPadding(sp, sp, sp, sp);
        holder.setClipToPadding(false);
        holder.addView(card, new FrameLayout.LayoutParams(cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT));
        return holder;
    }

    /** A small white rounded square with a navy QR-ish mark inside, drawn with shapes. */
    private static View glyph(Context context, float dp) {
        int outer = Math.round(30 * dp);
        FrameLayout box = new FrameLayout(context);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(Color.WHITE);
        boxBg.setCornerRadius(7 * dp);
        box.setBackground(boxBg);
        box.setLayoutParams(new LinearLayout.LayoutParams(outer, outer));
        int cell = Math.round(7 * dp);
        int inset = Math.round(6 * dp);
        int[][] corners = {{0, 0}, {1, 0}, {0, 1}};
        for (int[] c : corners) {
            View dot = new View(context);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setColor(NAVY);
            dotBg.setCornerRadius(1.5f * dp);
            dot.setBackground(dotBg);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(cell, cell);
            lp.leftMargin = c[0] == 0 ? inset : outer - inset - cell;
            lp.topMargin = c[1] == 0 ? inset : outer - inset - cell;
            box.addView(dot, lp);
        }
        return box;
    }

    private static TextView label(Context context, String value, int sp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sp);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private static TextView text(Context context, String value, int sp, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sp);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(context.getColor(R.color.text_primary));
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return view;
    }
}
