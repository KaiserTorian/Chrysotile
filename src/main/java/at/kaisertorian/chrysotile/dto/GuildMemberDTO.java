package at.kaisertorian.chrysotile.dto;

import discord4j.common.util.Snowflake;

import java.time.Instant;

public class GuildMemberDTO{

    private Snowflake guildId;
    private Snowflake userId;
    private Instant JoinDate;

    public Snowflake getGuildId() {
        return guildId;
    }

    public void setGuildId(Snowflake guildId) {
        this.guildId = guildId;
    }

    public Snowflake getUserId() {
        return userId;
    }

    public void setUserId(Snowflake userId) {
        this.userId = userId;
    }

    public Instant getJoinDate() {
        return JoinDate;
    }

    public void setJoinDate(Instant joinDate) {
        JoinDate = joinDate;
    }
}
