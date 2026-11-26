package co.edu.uac.msusuarioskyc.dao;

import co.edu.uac.msusuarioskyc.modelo.Usuario;
import co.edu.uac.msusuarioskyc.modelo.TokenReset;
import java.util.*;

public interface IUsuarioDAO {
    Usuario crear(Usuario u) throws Exception;
    Optional<Usuario> buscarPorCorreo(String correo) throws Exception;
    Optional<Usuario> buscarPorId(int id) throws Exception;
    List<Usuario> listarTodos() throws Exception;
    void actualizar(Usuario u) throws Exception;
    void guardarToken(TokenReset tr);
    Optional<TokenReset> buscarToken(String token);
    void eliminarToken(String token);
}
