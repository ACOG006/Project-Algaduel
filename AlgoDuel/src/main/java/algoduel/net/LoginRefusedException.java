package algoduel.net;

import java.io.IOException;

/** The host answered, but did not accept the nickname or the PIN. */
public final class LoginRefusedException extends IOException {

    private static final long serialVersionUID = 1L;

    public LoginRefusedException() {
        super("Login refused");
    }
}
