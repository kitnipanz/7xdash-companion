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
 * A blocking connection to the car's light show service for one job (the car check, a lamp show),
 * with calls made by hand. Everything is written to {@link DrlLog}. Not on the main thread.
 *
 * <p>Interfaces, from the decompiled service ({@code com.zeekr.lightshow.aidl}): {@code IMainLightShow}
 * #1 register, #3 car, #4 light data, #5 player; {@code ICarInterface} #1 int value, #3 boolean
 * value, #9 vehicle type; {@code IPlayerInterface} #3 stop, #4 app in front, #8 start,
 * #11 / #12 listener on / off.</p>
 */
final class LightShowLink implements AutoCloseable {

    static final String PACKAGE = StargateCurtain.PACKAGE;
    static final String SERVICE = "com.zeekr.lightshowservice.LightShowService";
    static final String MAIN = "com.zeekr.lightshow.aidl.IMainLightShow";
    static final String CAR = "com.zeekr.lightshow.aidl.car.ICarInterface";
    static final String PLAYER = "com.zeekr.lightshow.aidl.player.IPlayerInterface";
    static final String LISTENER = "com.zeekr.lightshow.aidl.player.IMatrixLightShowPlayerListener";

    static final int MAIN_REGISTER = 1;
    static final int MAIN_CAR = 3;
    static final int MAIN_PLAYER = 5;
    static final int CAR_INT = 1;
    static final int CAR_BOOLEAN = 3;
    static final int CAR_VEHICLE_TYPE = 9;
    static final int PLAYER_STOP = 3;
    static final int PLAYER_FOREGROUND = 4;
    static final int PLAYER_START = 8;
    static final int PLAYER_LISTEN = 11;
    static final int PLAYER_UNLISTEN = 12;

    static final long CONNECT_TIMEOUT_MS = 8_000;

    final Context app;
    final IBinder main;
    private final ServiceConnection connection;

    private LightShowLink(Context app, IBinder main, ServiceConnection connection) {
        this.app = app;
        this.main = main;
        this.connection = connection;
    }

    /** Binds and waits for the service. Throws with a line for the screen when it cannot. */
    static LightShowLink open(Context context) throws Exception {
        Context app = context.getApplicationContext();
        DrlLog.attach(app);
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
                DrlLog.w("service: light show service disconnected");
            }
        };
        boolean bound;
        try {
            bound = app.bindService(new Intent().setClassName(PACKAGE, SERVICE), c, Context.BIND_AUTO_CREATE);
        } catch (Throwable t) {
            DrlLog.w("service: bind threw " + t);
            bound = false;
        }
        if (!bound) {
            safeUnbind(app, c);
            throw new IllegalStateException("No light show service on this car (" + PACKAGE + ")");
        }
        if (!ready.await(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS) || got[0] == null) {
            safeUnbind(app, c);
            throw new IllegalStateException("The light show service did not answer");
        }
        return new LightShowLink(app, got[0], c);
    }

    @Override
    public void close() {
        safeUnbind(app, connection);
    }

    private static void safeUnbind(Context app, ServiceConnection c) {
        try {
            app.unbindService(c);
        } catch (Throwable ignored) {
            // never bound
        }
    }

    /** Registers as a client of the service, the way the Stargate does (not needed on every version). */
    void register() {
        String name = app.getPackageName();
        try {
            call(main, MAIN, MAIN_REGISTER, "register", p -> {
                p.writeStrongBinder(main);
                p.writeString(name);
            }, null);
        } catch (Exception e) {
            DrlLog.w("service: register " + e);
        }
    }

    /** One of the main interface's sub-interfaces (#3 car, #5 player); null when it gives none. */
    IBinder sub(int code, String what) throws Exception {
        IBinder[] out = new IBinder[1];
        call(main, MAIN, code, "get " + what, p -> { }, r -> out[0] = r.readStrongBinder());
        return out[0];
    }

    interface Writer {
        void write(Parcel p);
    }

    interface Reader {
        void read(Parcel reply);
    }

    /**
     * One call by hand, logged with what came back. transact() false means the service did not take
     * it (wrong code or descriptor); an exception the service threw is rethrown.
     */
    static void call(IBinder binder, String descriptor, int code, String what, Writer writer, Reader reader)
            throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        String name = what + " (" + descriptor.substring(descriptor.lastIndexOf('.') + 1) + " #" + code + ")";
        try {
            data.writeInterfaceToken(descriptor);
            writer.write(data);
            boolean took = binder.transact(code, data, reply, 0);
            if (!took) {
                DrlLog.w("service: " + name + " not taken");
                throw new IllegalStateException(what + " call not taken by the service (#" + code + ")");
            }
            try {
                reply.readException();
            } catch (Exception e) {
                DrlLog.w("service: " + name + " threw " + e);
                throw e;
            }
            if (reader != null) {
                reader.read(reply);
            }
            DrlLog.i("service: " + name + " ok, sent " + data.dataSize() + " B, reply " + reply.dataSize() + " B");
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
