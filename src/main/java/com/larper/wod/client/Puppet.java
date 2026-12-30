package com.larper.wod.client;

/** Somebody on the screen: where he stands, what he does and how his joints are bent right now. */
final class Puppet {

    int id, hp, max, side, flags, hero = -1;
    String model = "", name = "", key = "", look = "", magic = "";
    /** Whether anybody of the party can see him now. */
    boolean seen = true;
    float seenAt = -99;
    double x, z, tx, tz, y;
    float yaw, tyaw, step, moving;
    /** Current one-shot animation and the moment it began; talk lasts until talkEnd. */
    String anim = "";
    float animStart = -99, talkEnd = -99, hitAt = -99;
    boolean sit, fresh = true;
    final float[] pose = new float[17];
    float lastPose = -99;
    int hashStep;
    /** Where the head is turned against the body, for the one who watches. */
    float gaze = Float.NaN;
    /** How high above the ground, for those who are carried away. */
    float lift;
    /** Seconds since the flight and the bleeding began. */
    float rise, bleed;

    private String read, bare = ",";

    /** What he wears without the parts of the weapons, a comma before every word. */
    String plain() {
        if (read != look) bare = "," + (read = look).replaceAll("\\+[a-z+]+", "") + ",";
        return bare;
    }

    /** The weapon with what is fixed to it. */
    String rig(String weapon) {
        int i = ("," + look).indexOf("," + weapon + "+");
        return weapon.isEmpty() || i < 0 ? weapon : look.substring(i)
            .split("[.,]")[0];
    }

    /** How sure he is that somebody is there, per cent. */
    int notice;
    /** Weapons hang on the back and the belt while there is no fight; at stowAt the hand has gone for them. */
    boolean stowed, wants;
    float stowAt = -99;

    boolean chief() {
        return (flags & 32768) != 0;
    }

    static final float STOW = 0.55F;

    /** Takes the weapon in the hands or puts it away; a blow does not wait. */
    void arm(boolean fight, float t) {
        boolean strikes = (anim.equals("attack") || anim.equals("shoot") || anim.equals("slam")) && t - animStart < 4;
        boolean away = !fight && !strikes && !beast();
        if (away != wants) {
            wants = away;
            stowAt = t;
        }
        if (stowed != wants && (t - stowAt > STOW / 2 || strikes)) stowed = wants;
    }

    boolean beast() {
        return (flags & 512) != 0;
    }

    boolean down() {
        return (flags & 1) != 0;
    }

    /** 0 whole, 1 nothing but dust that has blown away. */
    float dust() {
        return Math.max(0, Math.min(1, (rise - 5.2F) / 2.2F));
    }

    void play(String a, float t) {
        anim = a;
        animStart = t;
        if (a.equals("hit")) hitAt = t;
    }

    void move(float dt) {
        double dx = tx - x, dz = tz - z, l = Math.hypot(dx, dz);
        if (fresh || l > 6) {
            x = tx;
            z = tz;
            yaw = tyaw;
            fresh = false;
            l = 0;
        }
        rise = (flags & 8192) == 0 ? 0 : rise + dt;
        bleed = (flags & 16384) == 0 ? 0 : bleed + dt;
        float r = Math.min(1, rise / 1.2F), u = Math.max(0, rise - 1);
        lift = (rise > 0 ? 0.14F : 0) + r * r * (3 - 2 * r) * 0.9F + u * u * 0.42F;
        double k = Math.min(1, dt * 11);
        x += dx * k * (l == 0 ? 0 : 1);
        z += dz * k * (l == 0 ? 0 : 1);
        float speed = (float) (l * k / Math.max(dt, 0.001));
        moving += (Math.min(1, speed / 2.2F) - moving) * Math.min(1, dt * 10);
        step += l * k * 2.7;
        float d = ((tyaw - yaw) % 360 + 540) % 360 - 180;
        yaw += d * Math.min(1, dt * 12);
    }
}
