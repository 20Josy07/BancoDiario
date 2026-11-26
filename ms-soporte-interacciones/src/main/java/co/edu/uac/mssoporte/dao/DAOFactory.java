package co.edu.uac.mssoporte.dao;

public final class DAOFactory {
    private static final DAOFactory INSTANCIA = new DAOFactory();
    private final IPqrDAO pqrDAO = new PqrMongoDAOImpl();
    private DAOFactory() {}
    public static DAOFactory get() { return INSTANCIA; }
    public IPqrDAO crearPqrDAO() { return pqrDAO; }
}
