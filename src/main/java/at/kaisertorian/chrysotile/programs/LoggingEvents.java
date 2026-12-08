package at.kaisertorian.chrysotile.programs;

import at.kaisertorian.chrysotile.Chrysotile;
import at.kaisertorian.chrysotile.commands.DiscordLogging;
import at.kaisertorian.chrysotile.dto.LoggingEventDTO;
import discord4j.common.util.Snowflake;
import discord4j.core.event.domain.guild.MemberJoinEvent;
import discord4j.core.event.domain.guild.MemberLeaveEvent;
import discord4j.core.event.domain.message.MessageCreateEvent;
import discord4j.core.object.entity.Member;
import discord4j.core.object.entity.User;
import discord4j.core.object.entity.channel.Channel;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.discordjson.json.ImmutableEmbedAuthorData;
import discord4j.discordjson.json.UserData;
import discord4j.rest.util.Color;
import org.reactivestreams.Publisher;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.PrimitiveIterator;
import java.util.function.Function;

public class LoggingEvents {

    private final Chrysotile chrysotile;


    public LoggingEvents(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;

        chrysotile.getGateway().on(MessageCreateEvent.class, this::debugEvent).subscribe();
        chrysotile.getGateway().on(MemberJoinEvent.class, this::onJoinEvent).subscribe();
        chrysotile.getGateway().on(MemberLeaveEvent.class, this::onLeaveEvent).subscribe();
    }

    private Publisher<?> debugEvent(MessageCreateEvent messageCreateEvent){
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
                .addField("Account age:", accountCreationTime + " ("+ accountAge + ")", false)
                .build();

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.DEBUG,messageCreateEvent.getGuild().block().getId().asLong(),embed);
        return Mono.empty();
    }

    private Publisher<?> onJoinEvent(MemberJoinEvent memberJoinEvent){

        String accountAge = "<t:" + chrysotile.getUtils().getAccountAge(memberJoinEvent.getMember()) + ":R>";
        String accountCreationTime = "<t:" + chrysotile.getUtils().getAccountAge(memberJoinEvent.getMember()) + ":d>";

        EmbedCreateSpec embed = EmbedCreateSpec.builder()
                .color(Color.GREEN)
                .title("Title")
                .thumbnail(memberJoinEvent.getMember().getAvatarUrl())
                .addField("Account Age:", accountCreationTime + " ("+ accountAge + ")",false)
                .build();

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.JOIN, memberJoinEvent.getGuildId().asLong(), embed);
        return Mono.empty();
    }

    private Publisher<?> onLeaveEvent(MemberLeaveEvent memberLeaveEvent) {

        EmbedCreateSpec embed = EmbedCreateSpec.builder()
                .color(Color.RED)
                .title("User left the server")
                .thumbnail(memberLeaveEvent.getUser().getAvatarUrl())
                .addField("Member since:", "TODO: Time", false)
                .build();

        sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes.LEAVE,memberLeaveEvent.getGuildId().asLong(),embed);
        return Mono.empty();
    }


    private void sendEmbedToAllLoggingChannels(DiscordLogging.LoggingTypes loggingType, Long guildId, EmbedCreateSpec embed){
        List<LoggingEventDTO> loggingEvents = chrysotile.getDataBaseManager().getLoggingChannelsDAO().getLoggingChannls(guildId, loggingType);

        for (LoggingEventDTO loggingEvent : loggingEvents) {
            Channel channel = chrysotile.getGateway().getChannelById(Snowflake.of(loggingEvent.channelId())).block();
            if (channel == null) {
                continue;
            }
            channel.getRestChannel().createMessage(embed.asRequest()).subscribe();
        }
    }

}
