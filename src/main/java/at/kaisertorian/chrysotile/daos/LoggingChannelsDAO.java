package at.kaisertorian.chrysotile.daos;

import at.kaisertorian.chrysotile.DataBaseManager;
import at.kaisertorian.chrysotile.commands.DiscordLogging;
import at.kaisertorian.chrysotile.dto.LoggingEventDTO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class LoggingChannelsDAO {
    private final DataBaseManager dbm;

    public LoggingChannelsDAO(DataBaseManager dbm) {
        this.dbm = dbm;
    }


    public int createTable() {
        return dbm.connect(connection -> {
            return connection.prepareStatement("""
                    CREATE TABLE IF NOT EXISTS logging_channels(
                        guildId INTEGER NOT NULL ,
                        channelId INTEGER NOT NULL ,
                        loggingType TEXT NOT NULL ,
                        PRIMARY KEY(guildId, channelId, loggingType) ON CONFLICT IGNORE
                    )""").executeUpdate();
        });
    }


    public int deleteTable() {
        return dbm.connect(connection -> {
            return connection.prepareStatement("""
                    DROP TABLE logging_channels""").executeUpdate();
        });
    }


    public List<LoggingEventDTO> getAllLoggingChannels(long guildId) {
        List<LoggingEventDTO> loggingEventDTOs = new ArrayList<LoggingEventDTO>();
        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    SELECT * FROM logging_channels WHERE GuildId = ?""");

            preparedStatement.setLong(1, guildId);

            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                long channelId = resultSet.getLong(2);
                String loggingTypeString = resultSet.getString(3);
                DiscordLogging.LoggingTypes loggingTypes = DiscordLogging.LoggingTypes.valueOf(loggingTypeString);

                loggingEventDTOs.add(new LoggingEventDTO(guildId, channelId, loggingTypes));

            }
            return 0;
        });

        return loggingEventDTOs;
    }

    public List<LoggingEventDTO> getLoggingEventsFromChannel(long guildId, long channel) {
        List<LoggingEventDTO> loggingEventDTOs = new ArrayList<LoggingEventDTO>();
        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    SELECT * FROM logging_channels WHERE guildId = ? AND channelId = ?""");

            preparedStatement.setLong(1, guildId);
            preparedStatement.setLong(2, channel);

            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                long channelId = resultSet.getLong(2);
                String loggingTypeString = resultSet.getString(3);
                DiscordLogging.LoggingTypes loggingTypes = DiscordLogging.LoggingTypes.valueOf(loggingTypeString);

                loggingEventDTOs.add(new LoggingEventDTO(guildId, channelId, loggingTypes));
            }
            return 0;
        });
        return loggingEventDTOs;
    }

    public List<LoggingEventDTO> getLoggingChannels(long guildId, DiscordLogging.LoggingTypes type){
        List<LoggingEventDTO> loggingEventDTOs = new ArrayList<LoggingEventDTO>();

        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    SELECT * FROM logging_channels WHERE guildId = ? AND loggingType = ?""");

            preparedStatement.setLong(1, guildId);
            preparedStatement.setString(2, type.name());

            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                long channelId = resultSet.getLong(2);
                String loggingTypeString = resultSet.getString(3);
                DiscordLogging.LoggingTypes loggingTypes = DiscordLogging.LoggingTypes.valueOf(loggingTypeString);

                loggingEventDTOs.add(new LoggingEventDTO(guildId, channelId, loggingTypes));
            }
            return 0;
        });

        return loggingEventDTOs;
    }

    public int addLoggingChannel(LoggingEventDTO lc) {
        return dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    INSERT INTO logging_channels 
                        (guildId, channelId, loggingType) VALUES (? ,?, ?)""");

            preparedStatement.setLong(1, lc.guildId());
            preparedStatement.setLong(2, lc.channelId());
            preparedStatement.setString(3, lc.loggingType().name());

            return preparedStatement.executeUpdate();

        });
    }

    public int removeLoggingChannel(LoggingEventDTO lc) {
        return dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    DELETE FROM logging_channels 
                        WHERE guildId = ? 
                        AND channelId = ? 
                        AND loggingType = ?""");

            preparedStatement.setLong(1, lc.guildId());
            preparedStatement.setLong(2, lc.channelId());
            preparedStatement.setString(3, lc.loggingType().name());

            return preparedStatement.executeUpdate();

        });
    }

}
