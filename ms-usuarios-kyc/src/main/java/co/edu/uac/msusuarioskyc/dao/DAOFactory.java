package co.edu.uac.msusuarioskyc.dao;

public class DAOFactory {
    private static volatile DAOFactory instance;
    private DAOFactory() {}

    public static DAOFactory get() {
        if (instance == null) synchronized (DAOFactory.class) {
            if (instance == null) instance = new DAOFactory();
        }
        return instance;
    }

    public IUsuarioDAO crearUsuarioDAO() { return new UsuarioDAOImpl(); }
}
