package at.kaisertorian.chrysotile.programs;

import at.kaisertorian.chrysotile.Chrysotile;
import at.kaisertorian.chrysotile.commands.DiscordLogging;
import at.kaisertorian.chrysotile.dto.LoggingEventDTO;
import discord4j.common.util.Snowflake;
import discord4j.core.event.domain.guild.MemberJoinEvent;
import discord4j.core.event.domain.guild.MemberLeaveEvent;
import discord4j.core.event.domain.message.MessageCreateEvent;
import discord4j.core.object.entity.Guild;
import discord4j.core.object.entity.Member;
import discord4j.core.object.entity.Role;
import discord4j.core.object.entity.User;
import discord4j.core.object.entity.channel.Channel;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.rest.util.Color;
import org.reactivestreams.Publisher;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


public class LoggingEvents {

    private final Chrysotile chrysotile;


    public LoggingEvents(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;

        chrysotile.getGateway().on(MessageCreateEvent.class, this::debugEvent).subscribe();
        chrysotile.getGateway().on(MemberJoinEvent.class, this::onJoinEvent).subscribe();
        chrysotile.getGateway().on(MemberLeaveEvent.class, this::onLeaveEvent).subscribe();
    }

    private Publisher<?> debugEvent(MessageCreateEvent messageCreateEvent) {
        if (messageCreateEvent.getMessage().getAuthor().isEmpty() ||
                messageCreateEvent.getMessage().getAuthor().get().getId().equals(chrysotile.getGateway().getSelfId())) {
            return Mono.empty();
        }

        User user = messageCreateEvent.getMessage().getAuthor().get();
        String accountAge = "<t:" + chrysotile.getUtils().getAccountAge(user) + ":R>";
        String accountCreationTime = "<t:" + chrysotile.getUtils().getAccountAge(user) + ":d>";

        EmbedCreateSpec embed = EmbedCreateSpec.builder()
                .color(Color.VIVID_VIOLET)
                .title("DEBUG EMBED")
                .addField("Account age:", accountCreationTime + " (" + accountAge + ")", false)
                .build();

        Guild guild = messageCreateEvent.getGuild().block();

        if (guild == null) {
            return Mono.empty();
        }

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.DEBUG, guild.getId().asLong(), embed);
        return Mono.empty();
    }

    private Publisher<?> onJoinEvent(MemberJoinEvent memberJoinEvent) {

        String accountAge = "<t:" + chrysotile.getUtils().getAccountAge(memberJoinEvent.getMember()) + ":R>";
        String accountCreationTime = "<t:" + chrysotile.getUtils().getAccountAge(memberJoinEvent.getMember()) + ":d>";

        EmbedCreateSpec embed = EmbedCreateSpec.builder()
                .color(Color.GREEN)
                .title("User joined the server")
                .author(memberJoinEvent.getMember().getDisplayName() + "joined the server", null, memberJoinEvent.getMember().getAvatarUrl())
                .addField("Account Age:", accountCreationTime + " | " + accountAge, false)
                .build();

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.JOIN, memberJoinEvent.getGuildId().asLong(), embed);
        return Mono.empty();
    }

//    FIXME: Only fires when the bot never went offline in between joining and leaving. DOTO: Some kind of member caching or force the bot to do that.
    private Publisher<?> onLeaveEvent(MemberLeaveEvent memberLeaveEvent) {

        Member member = memberLeaveEvent.getMember().orElse(null);
        if (member == null) {
            LoggerFactory.getLogger(getClass()).warn("No member in onLeaveEvent.");
            return Mono.empty();
        }

        Instant instant = member.getJoinTime().orElse(null);
        if (instant == null) {
            LoggerFactory.getLogger(getClass()).warn("No Instant in onLeaveEvent.");
            return Mono.empty();
        }

        Guild guid = memberLeaveEvent.getGuild().block();
        if (guid == null) {
            LoggerFactory.getLogger(getClass()).warn("No Guild in onLeaveEvent.");
            return Mono.empty();
        }

        String memberSince = chrysotile.getUtils().formatDuration(instant.until(Instant.now()));
        String joinTime = "<t:" + instant.getEpochSecond() + ":D>";

        String rollList = member.getRoleIds().stream()
                .map(guid::getRoleById)
                .sorted(Comparator.comparingInt(role -> {
                    Integer rolePos = role.flatMap(Role::getPosition).block();
                    return -Objects.requireNonNullElse(rolePos, Integer.MAX_VALUE);
                }))
                .map(role -> "<@&" + role.map(Role::getId).map(Snowflake::asString).block() + ">")
                .collect(Collectors.joining(", "));

        EmbedCreateSpec embed = EmbedCreateSpec.builder()
                .color(Color.RED)
                .title("User left the server")
                .author(member.getDisplayName() + "joined the server", null, member.getAvatarUrl())
                .addField("Member since:", joinTime + " | " + memberSince, false)
                .addField("Roles:", rollList, false)
                .build();

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.LEAVE, memberLeaveEvent.getGuildId().asLong(), embed);
        return Mono.empty();
    }


    private void sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes loggingType, Long guildId, EmbedCreateSpec embed) {
        List<LoggingEventDTO> loggingEvents = chrysotile.getDataBaseManager().getLoggingChannelsDAO().getLoggingChannels(guildId, loggingType);

        for (LoggingEventDTO loggingEvent : loggingEvents) {
            Channel channel = chrysotile.getGateway().getChannelById(Snowflake.of(loggingEvent.channelId())).block();
            if (channel == null) {
                continue;
            }
            channel.getRestChannel().createMessage(embed.asRequest()).subscribe();
        }
    }

}
