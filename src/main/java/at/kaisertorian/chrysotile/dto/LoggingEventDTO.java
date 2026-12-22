package at.kaisertorian.chrysotile.dto;

import at.kaisertorian.chrysotile.commands.DiscordLogging;

public record LoggingEventDTO(long guildId,
                              long channelId,
                              DiscordLogging.LoggingTypes loggingType) {

}
