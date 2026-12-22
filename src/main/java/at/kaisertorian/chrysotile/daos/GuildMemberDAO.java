package at.kaisertorian.chrysotile.daos;

import at.kaisertorian.chrysotile.DataBaseManager;
import at.kaisertorian.chrysotile.dto.GuildMemberDTO;
import discord4j.core.object.entity.Member;

public class GuildMemberDAO implements DataAccessObject {

    private final DataBaseManager dbm;

    public GuildMemberDAO(DataBaseManager dbm) {
        this.dbm = dbm;
    }


    public void createTable(){
        dbm.connect(connection -> {
            connection.prepareStatement("""
                    CREATE TABLE IF NOT EXISTS member_data(
                        guildId INTEGER NOT NULL ,
                        memberId INTEGER NOT NULL ,
                        joinDate INTEGER,
                        PRIMARY KEY(guildId, channelId) ON CONFLICT IGNORE
                    )""").executeUpdate();
        });
    }

    public void deleteTable(){
        dbm.connect(connection -> {
            connection.prepareStatement("""
                    DROP TABLE member_data""").executeUpdate();
        });
    }


    public GuildMemberDTO fetchMemberfromGuild(long guildId, long userId){
        dbm.connect(connection -> {

        });

        return new GuildMemberDTO();
    }

}
