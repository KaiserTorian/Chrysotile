package at.kaisertorian.chrysotile;

import at.kaisertorian.chrysotile.daos.LoggingChannelsDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DataBaseManager {
    private static final String FOLDER_LOCATION = "data";
    private static final String DB_FILENAME = "chrysotile.db";
    private static final String URL = "jdbc:sqlite:";
    private static final Logger log = LoggerFactory.getLogger(DataBaseManager.class);

    private final LoggingChannelsDAO loggingChannelsDAO = new LoggingChannelsDAO(this);

    public LoggingChannelsDAO getLoggingChannelsDAO() {
        return loggingChannelsDAO;
    }

    public DataBaseManager() {
        loggingChannelsDAO.createTable();
    }

    public interface SQLConsumer{
        int accept(Connection connection) throws SQLException;
    }

    public int connect(SQLConsumer consumer){
        File dbFile = new File(FOLDER_LOCATION + "/" + DB_FILENAME);
        if (!dbFile.exists()){
            try {
                if (!dbFile.getParentFile().mkdirs() || !dbFile.createNewFile()) {
                    log.warn("Database could not be created.");
                }
            } catch (IOException e){
                log.error("e: ", e);
            }
        }

        try (Connection connection = DriverManager.getConnection(URL + FOLDER_LOCATION + "/" + DB_FILENAME)) {
            return consumer.accept(connection);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

}
