package co.edu.uac.msprestamospagos.dao;

public final class DAOFactory {
    private static final DAOFactory INSTANCIA = new DAOFactory();
    private final IPrestamoDAO prestamoDAO = new PrestamoDAOImpl();
    private DAOFactory() {}
    public static DAOFactory get() { return INSTANCIA; }
    public IPrestamoDAO crearPrestamoDAO() { return prestamoDAO; }
}
