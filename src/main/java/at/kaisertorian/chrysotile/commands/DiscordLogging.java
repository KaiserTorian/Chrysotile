package at.kaisertorian.chrysotile.commands;

import at.kaisertorian.chrysotile.Chrysotile;
import at.kaisertorian.chrysotile.dto.LoggingEventDTO;
import discord4j.common.util.Snowflake;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.command.ApplicationCommandInteractionOption;
import discord4j.core.object.command.ApplicationCommandInteractionOptionValue;
import discord4j.core.object.command.ApplicationCommandOption;
import discord4j.core.object.entity.channel.Channel;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.discordjson.json.ApplicationCommandOptionChoiceData;
import discord4j.discordjson.json.ApplicationCommandOptionData;
import discord4j.discordjson.json.ApplicationCommandRequest;
import discord4j.discordjson.json.ImmutableApplicationCommandOptionData;
import discord4j.rest.util.Color;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

public class DiscordLogging {
    public enum LoggingTypes{
        DEBUG,
        JOIN,
        LEAVE,
    }

    private final Chrysotile chrysotile;


    public DiscordLogging(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;
        initCommands();
    }


    private void initCommands(){
        ApplicationCommandRequest loggingCommand = ApplicationCommandRequest.builder()
                .name("logging")
                .description("Manager logging on your guild.")

                .addOption(ApplicationCommandOptionData.builder()
                        .name("add")
                        .description("Add a new logging event to a channel.")
                        .type(ApplicationCommandOption.Type.SUB_COMMAND.getValue())
                        .addOption(ApplicationCommandOptionData.builder()
                                .name("channel")
                                .description("Text channel.")
                                .type(ApplicationCommandOption.Type.CHANNEL.getValue())
                                .required(true)
                                .build())

                        .addOption(addLoggigTypesAsChoice()
                                .name("event")
                                .description("Logging events.")
                                .type(ApplicationCommandOption.Type.STRING.getValue())
                                .required(true)
                                .build())
                        .build())

                .addOption(ApplicationCommandOptionData.builder()
                        .name("remove")
                        .description("Removes a logging event from a channel.")
                        .type(ApplicationCommandOption.Type.SUB_COMMAND.getValue())
                        .addOption(ApplicationCommandOptionData.builder()
                                .name("channel")
                                .description("Text channel")
                                .type(ApplicationCommandOption.Type.CHANNEL.getValue())
                                .required(true)
                                .build())
                        .addOption(addLoggigTypesAsChoice()
                                .name("event")
                                .description("Logging events.")
                                .type(ApplicationCommandOption.Type.STRING.getValue())
                                .required(true)
                                .build())
                        .build())

                .addOption(ApplicationCommandOptionData.builder()
                        .name("list")
                        .description("Show all logging events from a channel.")
                        .type(ApplicationCommandOption.Type.SUB_COMMAND.getValue())
                        .addOption(ApplicationCommandOptionData.builder()
                                .name("channel")
                                .description("Text Channel.")
                                .type(ApplicationCommandOption.Type.CHANNEL.getValue())
                                .required(true)
                                .build())
                        .build())
                .build();



        chrysotile.getClient().getApplicationService()
                .createGuildApplicationCommand(chrysotile.getClient().getApplicationId().block(),1002206629606981714L,loggingCommand).subscribe();

        chrysotile.getGateway().on(ChatInputInteractionEvent.class, event -> {

            if (!event.getCommandName().equals("logging")) {
                return Mono.empty();
            }
            String subCommandName = event.getOptions().stream().toList().getFirst().getName();


            switch (subCommandName){
                case "add":
                    return loggingAdd(event);
                case "remove":
                    return  loggingRemove(event);
                case "list":
                    return loggingList(event);
                default:
                    return Mono.empty();
            }

        }).subscribe();
    }


        private Mono<Void> loggingAdd(ChatInputInteractionEvent event){
        ApplicationCommandInteractionOption addOption = event.getOption("add")
                .orElseThrow(() -> new IllegalArgumentException("Missing add subcommand"));

        String eventValue = addOption.getOption("event")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asString)
                .orElseThrow(() -> new IllegalArgumentException("Missing event"));

            LoggingTypes loggingType = null;
            try {
                loggingType = LoggingTypes.valueOf(eventValue);
            } catch (IllegalArgumentException e) {
                return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Logging type not found."));
            }

            LoggingTypes finalLoggingType = loggingType;
            return addOption.getOption("channel")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asSnowflake)
                .map(channelId -> event.getClient().getChannelById(channelId))
                .orElse(Mono.empty())
                .flatMap(channel -> {
                    Optional<Snowflake> guildId = event.getInteraction().getGuildId();

                    if (channel == null){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel not found."));
                    }
                    if (channel.getType() != Channel.Type.GUILD_TEXT){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel needs to be a text channel."));
                    }
                    if (guildId.isEmpty()){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Command can only be used in a guild."));
                    }

                    LoggingEventDTO loggingEventDTO = new LoggingEventDTO(guildId.get().asLong(), channel.getId().asLong(), finalLoggingType);
                    chrysotile.getDataBaseManager().getLoggingChannelsDAO().addLoggingChannel(loggingEventDTO);
                    String msg = "<#"+channel.getId().asLong()+"> now logs **" + finalLoggingType.toString().toLowerCase() +"** events.";
                    return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(true,msg));
                });
    }


    private Mono<Void> loggingRemove(ChatInputInteractionEvent event){
        ApplicationCommandInteractionOption removeOption = event.getOption("remove")
                .orElseThrow(() -> new IllegalArgumentException("Missing remove subcommand"));

        String eventValue = removeOption.getOption("event")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asString)
                .orElse("*");

        LoggingTypes loggingType = null;
        try {
            loggingType = LoggingTypes.valueOf(eventValue);
        } catch (IllegalArgumentException e) {
            return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Logging type not found."));
        }

        LoggingTypes finalLoggingType = loggingType;
        return removeOption.getOption("channel")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asSnowflake)
                .map(channelId -> event.getClient().getChannelById(channelId))
                .orElse(Mono.empty())
                .flatMap(channel -> {
                    Optional<Snowflake> guildId = event.getInteraction().getGuildId();

                    if (channel == null){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel not found."));
                    }
                    if (channel.getType() != Channel.Type.GUILD_TEXT){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel needs to be a text channel."));
                    }
                    if (guildId.isEmpty()){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Command can only be used in a guild."));
                    }

                    LoggingEventDTO loggingEventDTO = new LoggingEventDTO(guildId.get().asLong(), channel.getId().asLong(), finalLoggingType);
                    chrysotile.getDataBaseManager().getLoggingChannelsDAO().removeLoggingChannel(loggingEventDTO);
                    String msg = "<#"+channel.getId().asLong()+"> now no longer logs **" + finalLoggingType.toString().toLowerCase() +"** events.";
                    return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(true,msg));
                });

    }

    private Mono<Void> loggingList(ChatInputInteractionEvent event){
        ApplicationCommandInteractionOption listOption = event.getOption("list")
                .orElseThrow(() -> new IllegalArgumentException("Missing remove subcommand"));

        return listOption.getOption("channel")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asSnowflake)
                .map(channelId -> event.getClient().getChannelById(channelId))
                .orElse(Mono.empty())
                .flatMap(channel -> {
                    Optional<Snowflake> guildId = event.getInteraction().getGuildId();

                    if (channel == null){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel not found."));
                    }
                    if (channel.getType() != Channel.Type.GUILD_TEXT){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Channel needs to be a text channel."));
                    }
                    if (guildId.isEmpty()){
                        return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false,"Command can only be used in a guild."));
                    }

                    List<LoggingEventDTO> loggingEventDTOs = chrysotile.getDataBaseManager().getLoggingChannelsDAO().getLoggingEventsFromChannel(guildId.get().asLong(),channel.getId().asLong());

                    if (loggingEventDTOs.isEmpty()){
                        String title = "No logging events in <#"+channel.getId().asLong()+">";
                        EmbedCreateSpec replyEmbed = EmbedCreateSpec.builder()
                                .color(Color.RED)
                                .addField(title," ",false)
                                .build();

                        return event.reply().withEmbeds(replyEmbed);
                    }

//                    FIXME: "," at the end of the list
                    String loggingList = "";
                    for (LoggingEventDTO loggingEventDTO : loggingEventDTOs) {
                        loggingList += "- " + chrysotile.getUtils().capitalizeFirstLetter(loggingEventDTO.loggingType().name().toLowerCase()) + "\n";
                    }

                    String title = "Logging events in <#"+channel.getId().asLong()+">:";
                    EmbedCreateSpec replyEmbed = EmbedCreateSpec.builder()
                            .color(Color.GREEN)
                            .addField(title, loggingList, false)
                            .build();

                    return event.reply().withEmbeds(replyEmbed);


                });
    }

    private ImmutableApplicationCommandOptionData.Builder addLoggigTypesAsChoice(){
        ImmutableApplicationCommandOptionData.Builder builder = ApplicationCommandOptionData.builder();

        for (LoggingTypes lt: LoggingTypes.values()){
            builder.addChoice(ApplicationCommandOptionChoiceData.builder()
                    .name(chrysotile.getUtils().capitalizeFirstLetter(lt.name().toLowerCase()))
                    .value(lt)
                    .build());
        }

        return builder;
    }

}

