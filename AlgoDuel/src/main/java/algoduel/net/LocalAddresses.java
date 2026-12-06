package algoduel.net;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The IPv4 addresses of this computer, so the host can tell them to the guest.
 * Wi-Fi, a phone hotspot, a cable and Bluetooth tethering (PAN) all appear here as normal network cards.
 */
public final class LocalAddresses {

    private LocalAddresses() {
    }

    /** Lines like "192.168.43.1 (wlan0)". Empty if the computer is not in any network. */
    public static List<String> list() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!card.isUp() || card.isLoopback()) {
                    continue;
                }
                for (InetAddress address : Collections.list(card.getInetAddresses())) {
                    if (address instanceof Inet4Address) {
                        result.add(address.getHostAddress() + " (" + card.getDisplayName() + ")");
                    }
                }
            }
        } catch (SocketException e) {
            // no list available: the screen then asks the person to look at the system settings
        }
        return result;
    }
}
