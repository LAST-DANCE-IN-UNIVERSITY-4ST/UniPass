package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import vn.unipass.domain.guard.SimAttempt;
import vn.unipass.domain.guard.SimCard;
import vn.unipass.domain.guard.SimRide;
import vn.unipass.domain.guard.SimTap;

/**
 * Makes simulated cards, the same ones for the same seed (SPECS Q12: seed 42, 3,000 normal and 90 fraud). It includes hard cases in both
 * directions: normal cards that look suspicious (a wrong stop reading, a shared family phone) and fraud cards that look calm (a normal ride with
 * a few expired QR codes). The scenario shares and counts below are the simulation's own assumptions, not facts from a document.
 * Stops are references (kind and index) that the service maps to real stops of the seeded network.
 */
public final class GuardSimulationGenerator {

    public static final String ORDINARY = "ORDINARY";
    public static final String ODD_SPEED = "ODD_SPEED";
    public static final String FAMILY_PHONE = "FAMILY_PHONE";
    public static final String SHARED_FAR = "SHARED_FAR";
    public static final String SUBTLE = "SUBTLE";

    private static final long HOUR = 3600;
    private static final long MINUTE = 60;

    private GuardSimulationGenerator() {
    }

    /** Normal cards first, then fraud cards, each with its own scenario; legCount and farPairCount bound the stop indexes used. */
    public static List<SimCard> generate(long seed, int normalCards, int fraudCards, int legCount, int farPairCount) {
        Random rng = new Random(seed);
        List<SimCard> cards = new ArrayList<>();
        for (int i = 0; i < normalCards; i++) {
            cards.add(normal(i, rng, legCount, farPairCount));
        }
        for (int i = 0; i < fraudCards; i++) {
            cards.add(fraud(normalCards + i, rng, legCount, farPairCount));
        }
        return cards;
    }

    private static SimCard normal(int index, Random rng, int legCount, int farPairCount) {
        double pick = rng.nextDouble();
        long start = rng.nextInt(10 * (int) HOUR);
        int leg = rng.nextInt(legCount);
        int device = rng.nextInt(400);
        List<SimTap> taps = new ArrayList<>();
        List<SimAttempt> attempts = new ArrayList<>();
        List<SimRide> rides = new ArrayList<>();
        if (pick < 0.94) {
            int rideCount = rng.nextDouble() < 0.3 ? 2 : 1;
            long at = start;
            for (int r = 0; r < rideCount; r++) {
                long duration = (10 + rng.nextInt(31)) * MINUTE;
                addRide(taps, rides, at, duration, device, "LEG", leg);
                at += duration + (2 + rng.nextInt(4)) * HOUR;
            }
            if (rng.nextDouble() < 0.05) {
                attempts.add(new SimAttempt(start - 30, device, "QR_CODE_EXPIRED"));
            }
            return new SimCard(index, false, ORDINARY, taps, attempts, rides);
        }
        if (pick < 0.97) {
            int far = rng.nextInt(farPairCount);
            addRide(taps, rides, start, (8 + rng.nextInt(5)) * MINUTE, device, "FAR", far);
            return new SimCard(index, false, ODD_SPEED, taps, attempts, rides);
        }
        long duration = (6 + rng.nextInt(5)) * MINUTE;
        taps.add(new SimTap(start, device, "LEG_FROM", leg, "IN"));
        taps.add(new SimTap(start + duration, device + 1, "LEG_TO", leg, "OUT"));
        rides.add(new SimRide(start, start + duration, "LEG", leg));
        int expired = 2 + rng.nextInt(2);
        for (int k = 0; k < expired; k++) {
            attempts.add(new SimAttempt(start - (k + 1) * 20L, device, "QR_CODE_EXPIRED"));
        }
        return new SimCard(index, false, FAMILY_PHONE, taps, attempts, rides);
    }

    private static SimCard fraud(int index, Random rng, int legCount, int farPairCount) {
        long start = rng.nextInt(10 * (int) HOUR);
        int device = rng.nextInt(400);
        List<SimTap> taps = new ArrayList<>();
        List<SimAttempt> attempts = new ArrayList<>();
        List<SimRide> rides = new ArrayList<>();
        if (rng.nextDouble() < 0.65) {
            int far = rng.nextInt(farPairCount);
            long gap = (120 + rng.nextInt(181));
            taps.add(new SimTap(start, device, "FAR_FROM", far, "IN"));
            taps.add(new SimTap(start + gap, device + 1, "FAR_TO", far, "IN"));
            rides.add(new SimRide(start, null, "FAR_FROM", far));
            rides.add(new SimRide(start + gap, null, "FAR_TO", far));
            int expired = 2 + rng.nextInt(5);
            for (int k = 0; k < expired; k++) {
                attempts.add(new SimAttempt(start - (k + 1) * 15L, device, "QR_CODE_EXPIRED"));
            }
            if (rng.nextDouble() < 0.15) {
                attempts.add(new SimAttempt(start + 10, device, "TAP_ALREADY_IN"));
            }
            return new SimCard(index, true, SHARED_FAR, taps, attempts, rides);
        }
        int leg = rng.nextInt(legCount);
        long duration = (8 + rng.nextInt(10)) * MINUTE;
        boolean twoDevices = rng.nextDouble() < 0.5;
        taps.add(new SimTap(start, device, "LEG_FROM", leg, "IN"));
        taps.add(new SimTap(start + duration, twoDevices ? device + 1 : device, "LEG_TO", leg, "OUT"));
        rides.add(new SimRide(start, start + duration, "LEG", leg));
        int expired = 1 + rng.nextInt(4);
        for (int k = 0; k < expired; k++) {
            attempts.add(new SimAttempt(start - (k + 1) * 25L, device, "QR_CODE_EXPIRED"));
        }
        if (rng.nextDouble() < 0.2) {
            attempts.add(new SimAttempt(start - 5, device, "INSUFFICIENT_BALANCE"));
        }
        return new SimCard(index, true, SUBTLE, taps, attempts, rides);
    }

    private static void addRide(List<SimTap> taps, List<SimRide> rides, long at, long duration, int device, String kind, int index) {
        taps.add(new SimTap(at, device, kind + "_FROM", index, "IN"));
        taps.add(new SimTap(at + duration, device, kind + "_TO", index, "OUT"));
        rides.add(new SimRide(at, at + duration, kind, index));
    }
}
