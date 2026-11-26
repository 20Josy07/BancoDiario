package co.edu.uac.msusuarioskyc.modelo;

import java.time.LocalDateTime;

public class TokenReset {
    public String token;
    public String correo;
    public LocalDateTime expira;
    public int intentos;

    public TokenReset() {}

    public TokenReset(String token, String correo, LocalDateTime expira) {
        this.token = token;
        this.correo = correo;
        this.expira = expira;
        this.intentos = 0;
    }
}
