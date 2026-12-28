package at.kaisertorian.chrysotile.dto;

import discord4j.common.util.Snowflake;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

public class GuildMemberDTO{

    private Snowflake guildId;
    private Snowflake userId;
    private Instant joinDate;
    private Snowflake inviteLink;

    public Snowflake getInviteLink() {
        return inviteLink;
    }

    public void setInviteLink(Snowflake inviteLink) {
        this.inviteLink = inviteLink;
    }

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

    @Nullable
    public Instant getJoinDate() {
        return joinDate;
    }

    public void setJoinDate(Instant joinDate) {
        this.joinDate = joinDate;
    }
}
