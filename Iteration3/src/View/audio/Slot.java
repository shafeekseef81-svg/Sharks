package View.audio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The music, or the ambience: one track is heard, the others fade out. Used only on the mixing thread.
 *
 * <p>Asking for the track that is already playing (or fading out, or held) brings that same voice back, so the
 * music does not start again from the beginning. A held voice keeps its place while it is silent: the music of
 * the level waits there while a question card has its own music. A track played "until its end" (the opening)
 * holds back any other request; the last request starts so that it is fully in when the track ends.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
final class Slot {

    /** A track request in frames, see {@link AudioEngine.Track}. */
    record Request(String name, AudioData data, boolean loop, int fadeIn, int fadeOut, double level,
                   boolean holdOthers, int delay, boolean untilEnd) {
    }

    final List<Voice> voices = new ArrayList<>();
    private Voice locked;
    private Request pending;

    void request(Request r) {
        if (locked != null && !locked.finished) {
            pending = r;                                    // the newest request wins
            return;
        }
        locked = null;
        apply(r, null);
    }

    private void apply(Request r, Voice keep) {
        Voice target = null;
        if (r.data() != null) {
            for (Voice v : voices) {
                if (!v.finished && v.name.equals(r.name()) && v.data == r.data()) {
                    target = v;
                }
            }
            if (target == null) {
                target = new Voice(r.name(), r.data(), r.loop());
                target.delay = r.delay();
                target.level = r.level();
                voices.add(target);
            }
            target.loop = r.loop();
            target.hold = false;
            target.levelTarget = r.level();
            target.fadeTo(1, r.fadeIn());
            if (r.untilEnd()) {
                locked = target;
            }
        }
        for (Voice v : voices) {
            if (v != target && v != keep) {
                v.hold = r.holdOthers() && v.loop;
                v.fadeTo(0, r.fadeOut());
            }
        }
    }

    void mix(float[] left, float[] right, int n, float[] tl, float[] tr) {
        if (locked != null) {
            if (pending != null) {
                int lead = pending.fadeIn() + pending.delay();
                if (locked.finished || locked.position + lead >= locked.data.frames()) {
                    // The opening plays out to its last note; the next track rises under its ending.
                    Voice keep = locked;
                    Request next = pending;
                    locked = null;
                    pending = null;
                    apply(next, keep);
                }
            } else if (locked.finished) {
                locked = null;
            }
        }
        for (Voice v : voices) {
            v.mix(left, right, n, tl, tr);
        }
        voices.removeIf(v -> v.finished);
    }

    void stopAll(int fadeOut) {
        locked = null;
        pending = null;
        for (Voice v : voices) {
            v.hold = false;
            v.fadeTo(0, fadeOut);
        }
    }

    /** @return the tracks that are heard or coming in, oldest first */
    List<String> audible() {
        List<String> names = new ArrayList<>();
        for (Voice v : voices) {
            if (!v.finished && !v.fadingOut()) {
                names.add(v.name);
            }
        }
        if (pending != null && pending.data() != null) {
            names.add(pending.name() + " (next)");
        }
        return names;
    }

    /** @return the frame each voice will play next, by track name */
    Map<String, Integer> positions() {
        Map<String, Integer> at = new LinkedHashMap<>();
        for (Voice v : voices) {
            at.put(v.name, v.position);
        }
        return at;
    }

    /** @return the volume of each voice now (fader curve times level), by track name */
    Map<String, Double> gains() {
        Map<String, Double> g = new LinkedHashMap<>();
        for (Voice v : voices) {
            g.put(v.name, Math.sin(v.fader * Math.PI / 2) * v.level);
        }
        return g;
    }
}
