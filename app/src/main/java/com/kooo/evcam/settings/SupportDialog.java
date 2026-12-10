package com.kooo.evcam.settings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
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

        int qrPx = Math.round(260 * dp);
        Bitmap qr = QrCode.encode(PromptPay.payload(PromptPay.SUPPORT_PHONE), qrPx);
        ImageView image = new ImageView(context);
        image.setBackgroundColor(Color.WHITE);
        if (qr != null) {
            image.setImageBitmap(qr);
        }
        image.setContentDescription(context.getString(R.string.support_qr_desc));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(qrPx, qrPx);
        lp.topMargin = Math.round(16 * dp);
        lp.bottomMargin = Math.round(8 * dp);
        root.addView(image, lp);

        // Just say it is PromptPay: no name, number or how-to (the payer's bank app shows the rest)
        root.addView(text(context, context.getString(R.string.support_promptpay), 20, true));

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
