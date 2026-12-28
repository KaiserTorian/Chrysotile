package at.kaisertorian.chrysotile.daos;

import at.kaisertorian.chrysotile.DataBaseManager;
import at.kaisertorian.chrysotile.dto.GuildMemberDTO;
import discord4j.common.util.Snowflake;
import org.checkerframework.checker.units.qual.A;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class GuildMemberDAO implements DataAccessObject {

    private final DataBaseManager dbm;

    public GuildMemberDAO(DataBaseManager dbm) {
        this.dbm = dbm;
    }


    public void createTable() {
        dbm.connect(connection -> {
            connection.prepareStatement("""
                    CREATE TABLE IF NOT EXISTS guild_members(
                        guildId INTEGER NOT NULL ,
                        userId INTEGER NOT NULL ,
                        joinDate INTEGER,
                        PRIMARY KEY(guildId, userId) ON CONFLICT IGNORE
                    )""").executeUpdate();
        });
    }

    public void deleteTable() {
        dbm.connect(connection -> {
            connection.prepareStatement("""
                    DROP TABLE guild_members""").executeUpdate();
        });
    }


    public void insertGuildMember(GuildMemberDTO guildMemberDTO) {
        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    INSERT INTO guild_members\s
                    (guildId, userId, joinDate) VALUES (? ,?, ?)
                    """);

            preparedStatement.setLong(1, guildMemberDTO.getGuildId().asLong());
            preparedStatement.setLong(2, guildMemberDTO.getUserId().asLong());
            if (guildMemberDTO.getJoinDate() != null) {
                preparedStatement.setLong(3, guildMemberDTO.getJoinDate().getEpochSecond());
            } else {
                preparedStatement.setNull(3, Types.INTEGER);
            }

            preparedStatement.execute();
        });
    }


    public void insertGuildMembers(List<GuildMemberDTO> guildMemberDTOs) {
        dbm.connect(connection -> {
            connection.setAutoCommit(false);

            for (GuildMemberDTO guildMemberDTO : guildMemberDTOs) {
                PreparedStatement preparedStatement = connection.prepareStatement("""
                        INSERT INTO guild_members\s
                        (guildId, userId, joinDate) VALUES (? ,?, ?)
                        """);

                preparedStatement.setLong(1, guildMemberDTO.getGuildId().asLong());
                preparedStatement.setLong(2, guildMemberDTO.getUserId().asLong());
                if (guildMemberDTO.getJoinDate() != null) {
                    preparedStatement.setLong(3, guildMemberDTO.getJoinDate().getEpochSecond());
                } else {
                    preparedStatement.setNull(3, Types.INTEGER);
                }
                preparedStatement.execute();
            }

            connection.commit();
        });
    }


    public GuildMemberDTO fetchMemberfromGuild(long guildId, long userId) {
        GuildMemberDTO guildMemberDTO = new GuildMemberDTO();
        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    SELECT * FROM guild_members WHERE guildId = ? AND userId = ? LIMIT 1""");

            preparedStatement.setLong(1, guildId);
            preparedStatement.setLong(2, userId);

            ResultSet resultSet = preparedStatement.executeQuery();

            resultSet.next();

            guildMemberDTO.setGuildId(Snowflake.of(resultSet.getLong(1)));
            guildMemberDTO.setUserId(Snowflake.of(resultSet.getLong(2)));
            guildMemberDTO.setJoinDate(readJoinDate(resultSet));

        });

        return guildMemberDTO;
    }


    public List<GuildMemberDTO> fetchAllMmebersFormGuild(Long guildId){
        List<GuildMemberDTO> guildMemberDTOs = new ArrayList<GuildMemberDTO>();
        dbm.connect(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement("""
                    SELECT * FROM guild_members WHERE guildId = ?""");

            preparedStatement.setLong(1, guildId);


            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()){
                GuildMemberDTO guildMemberDTO = new GuildMemberDTO();

                guildMemberDTO.setGuildId(Snowflake.of(resultSet.getLong(1)));
                guildMemberDTO.setUserId(Snowflake.of(resultSet.getLong(2)));
                guildMemberDTO.setJoinDate(readJoinDate(resultSet));
                guildMemberDTOs.add(guildMemberDTO);

            }
        });


        return guildMemberDTOs;
    }

    public List<GuildMemberDTO> fetchAllMembers() {
        List<GuildMemberDTO> guildMemberDTOs = new ArrayList<GuildMemberDTO>();


        dbm.connect(connection -> {
            ResultSet resultSet = connection.prepareStatement("""
                    SELECT * FROM guild_members""").executeQuery();

            while (resultSet.next()){
                GuildMemberDTO guildMemberDTO = new GuildMemberDTO();

                guildMemberDTO.setGuildId(Snowflake.of(resultSet.getLong(1)));
                guildMemberDTO.setUserId(Snowflake.of(resultSet.getLong(2)));
                guildMemberDTO.setJoinDate(readJoinDate(resultSet));
                guildMemberDTOs.add(guildMemberDTO);

            }
        });
        return guildMemberDTOs;
    }

    private Instant readJoinDate(ResultSet resultSet) throws SQLException {
        long joinDate = resultSet.getLong(3);
        return resultSet.wasNull() ? null : Instant.ofEpochSecond(joinDate);
    }
}
