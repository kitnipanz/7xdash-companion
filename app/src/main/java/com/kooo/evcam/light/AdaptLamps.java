package com.kooo.evcam.light;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Parcel;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Starts and stops the lamp script already loaded in the car's lamps, by hand, the way the light
 * show service does it at the end of its 5 s count down: through the ECARX adapt service
 * ({@code com.zeekrlife.adaptservice}, exported, no permission), {@code IAdapt.getAdaptService("car_internal")},
 * then {@code IAdaptInternal.set("Adapt-Lightshow", "MSGID_SET_START_LIGHTING_SHOW", "")}.
 *
 * <p>From the decompiled car apps (LightingShowImpl, AdaptInternalImplLightShow): START also asks
 * the windows down (the same as every light show), STOP asks them up. Not on the main thread.</p>
 */
final class AdaptLamps {

    static final String PACKAGE = "com.zeekrlife.adaptservice";
    static final String ACTION = "com.zeekrlife.adaptapi.base.adapt.IAdapt";
    static final String ADAPT = "com.zeekrlife.adaptapi.base.adapt.IAdapt";
    static final String INTERNAL = "com.zeekrlife.adaptapi.base.adapt.internal.IAdaptInternal";
    static final int ADAPT_GET_SERVICE = 1;
    /** {@code set(domain, msgId, json)}, one-way. */
    static final int INTERNAL_SET = 1;
    static final String DOMAIN = "Adapt-Lightshow";
    static final String START = "MSGID_SET_START_LIGHTING_SHOW";
    static final String STOP = "MSGID_SET_STOP_LIGHTING_SHOW";
    /**
     * Only the lamps' light show switch ({@code EXTRLISHOWACTVNREQ}), with {@code {"SWITCHSTATUS":1|0}}:
     * START and STOP also move the windows, this does not.
     */
    static final String SWITCH = "MSGID_SET_LIGHTING_SHOW_SWITCH_CONTROL";
    static final long CONNECT_TIMEOUT_MS = 5_000;

    private AdaptLamps() {
    }

    static void start(Context context) throws Exception {
        send(context, START, "");
    }

    static void stop(Context context) throws Exception {
        send(context, STOP, "");
    }

    /** Lamps on or off without touching the windows. Not yet seen on the car. */
    static void lampsOnly(Context context, boolean on) throws Exception {
        send(context, SWITCH, "{\"SWITCHSTATUS\":" + (on ? 1 : 0) + "}");
    }

    private static void send(Context context, String msgId, String json) throws Exception {
        Context app = context.getApplicationContext();
        IBinder[] got = new IBinder[1];
        CountDownLatch ready = new CountDownLatch(1);
        ServiceConnection c = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                got[0] = service;
                ready.countDown();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        boolean bound;
        try {
            bound = app.bindService(new Intent(ACTION).setPackage(PACKAGE), c, Context.BIND_AUTO_CREATE);
        } catch (Throwable t) {
            DrlLog.w("adapt: bind threw " + t);
            bound = false;
        }
        try {
            if (!bound) {
                throw new IllegalStateException("No adapt service on this car (" + PACKAGE + ")");
            }
            if (!ready.await(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS) || got[0] == null) {
                throw new IllegalStateException("The adapt service did not answer");
            }
            IBinder internal = internal(got[0]);
            if (internal == null) {
                throw new IllegalStateException("The adapt service gave no car_internal");
            }
            Parcel data = Parcel.obtain();
            try {
                data.writeInterfaceToken(INTERNAL);
                data.writeString(DOMAIN);
                data.writeString(msgId);
                data.writeString(json);
                boolean took = internal.transact(INTERNAL_SET, data, null, IBinder.FLAG_ONEWAY);
                DrlLog.i("adapt: " + msgId + " " + json + (took ? " sent" : " NOT taken"));
                if (!took) {
                    throw new IllegalStateException(msgId + " not taken by the adapt service");
                }
            } finally {
                data.recycle();
            }
        } finally {
            try {
                app.unbindService(c);
            } catch (Throwable ignored) {
                // never bound
            }
        }
    }

    private static IBinder internal(IBinder adapt) throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(ADAPT);
            data.writeString("car_internal");
            if (!adapt.transact(ADAPT_GET_SERVICE, data, reply, 0)) {
                throw new IllegalStateException("getAdaptService not taken");
            }
            reply.readException();
            return reply.readStrongBinder();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
