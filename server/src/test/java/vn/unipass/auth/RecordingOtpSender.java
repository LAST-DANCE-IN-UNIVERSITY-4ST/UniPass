package vn.unipass.auth;

import java.util.ArrayList;
import java.util.List;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpSender;

/** In-memory fake of the OtpSender port: keeps every code it was asked to send (srs-01 UP-IAM-16). */
public class RecordingOtpSender implements OtpSender {

    public record Sent(String destination, String code, OtpPurpose purpose) {}

    private final List<Sent> sent = new ArrayList<>();

    @Override
    public synchronized void send(String destination, String code, OtpPurpose purpose) {
        sent.add(new Sent(destination, code, purpose));
    }

    public synchronized void clear() {
        sent.clear();
    }

    public synchronized List<Sent> sentTo(String destination) {
        return sent.stream().filter(s -> s.destination().equalsIgnoreCase(destination)).toList();
    }

    public synchronized int count() {
        return sent.size();
    }

    public synchronized Sent lastTo(String destination) {
        List<Sent> list = sentTo(destination);
        if (list.isEmpty()) {
            throw new AssertionError("No OTP was sent to " + destination);
        }
        return list.get(list.size() - 1);
    }
}
