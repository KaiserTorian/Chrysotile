package at.kaisertorian.chrysotile.commands;

import at.kaisertorian.chrysotile.Chrysotile;
import at.kaisertorian.chrysotile.dto.GuildMemberDTO;
import discord4j.common.util.Snowflake;
import discord4j.core.event.domain.interaction.ButtonInteractionEvent;
import discord4j.core.event.domain.interaction.ChatInputInteractionEvent;
import discord4j.core.object.command.ApplicationCommandInteractionOption;
import discord4j.core.object.command.ApplicationCommandInteractionOptionValue;
import discord4j.core.object.command.ApplicationCommandOption;
import discord4j.core.object.component.ActionRow;
import discord4j.core.object.component.Button;
import discord4j.core.object.component.TopLevelMessageComponent;
import discord4j.core.object.entity.Guild;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.discordjson.json.ApplicationCommandOptionData;
import discord4j.discordjson.json.ApplicationCommandRequest;
import discord4j.discordjson.json.ImmutableApplicationCommandRequest;
import discord4j.rest.util.Color;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
// TODO: rewrite by hand
public class DebugCommands {

    private static final int MEMBERS_PER_PAGE = 25;
    private static final int MAX_FIELD_LENGTH = 1000;
    private static final String CUSTOM_ID_PREFIX = "dbmembers:";
    private static final long SESSION_TTL_SECONDS = 30 * 60;

    private final List<Long> debugServers = new ArrayList<Long>(
            Arrays.asList(1587060508220067900L,
                    1002206629606981714L)
    );
    private final Chrysotile chrysotile;
    private final Map<String, MemberPageSession> sessions = new ConcurrentHashMap<>();

    public DebugCommands(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;
        initCommands();
        initPaginationListener();
    }

    private void initCommands() {
        ImmutableApplicationCommandRequest command = ApplicationCommandRequest.builder()
                .name("debug")
                .description("Debug commands.")
                .addOption(ApplicationCommandOptionData.builder()
                        .name("listdbmembers")
                        .description("List all guild members stored in the database.")
                        .type(ApplicationCommandOption.Type.SUB_COMMAND.getValue())
                        .addOption(ApplicationCommandOptionData.builder()
                                .name("guildid")
                                .description("Optional server ID to filter by.")
                                .type(ApplicationCommandOption.Type.STRING.getValue())
                                .build())
                        .build())
                .build();

        Long appId = chrysotile.getClient().getApplicationId().block();
        if (appId == null) {
            LoggerFactory.getLogger(getClass()).warn("ApplicationId missing, could not add slash commands.");
            return;
        }

        for (Long debugServer : debugServers) {
            chrysotile.getClient().getApplicationService()
                    .createGuildApplicationCommand(appId, debugServer, command).subscribe();
        }

        chrysotile.getGateway().on(ChatInputInteractionEvent.class, event -> {

            if (!event.getCommandName().equals("debug") || event.getOptions().isEmpty()) {
                return Mono.empty();
            }
            String subCommandName = event.getOptions().stream().toList().getFirst().getName();

            return switch (subCommandName) {
                case "listdbmembers" -> listDbMembers(event);
                default -> Mono.empty();
            };

        }).subscribe();
    }

    private Mono<Void> listDbMembers(ChatInputInteractionEvent event) {
        ApplicationCommandInteractionOption listOption = event.getOption("listdbmembers")
                .orElseThrow(() -> new IllegalArgumentException("Missing listdbmembers subcommand"));

        Long guildId = null;
        var guildIdValue = listOption.getOption("guildid")
                .flatMap(ApplicationCommandInteractionOption::getValue)
                .map(ApplicationCommandInteractionOptionValue::asString);
        if (guildIdValue.isPresent()) {
            try {
                guildId = Long.parseLong(guildIdValue.get());
            } catch (NumberFormatException e) {
                return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false, "Invalid server ID."));
            }
        }

        List<GuildMemberDTO> members = guildId == null
                ? chrysotile.getDataBaseManager().getGuildMemberDAO().fetchAllMembers()
                : chrysotile.getDataBaseManager().getGuildMemberDAO().fetchAllMmebersFormGuild(guildId);
        members.sort(Comparator.comparingLong((GuildMemberDTO member) -> member.getGuildId().asLong())
                .thenComparingLong(member -> member.getUserId().asLong()));

        if (members.isEmpty()) {
            String message = guildId == null
                    ? "No guild members found in the database."
                    : "No guild members found in the database for server `" + guildId + "`.";
            return event.reply().withEmbeds(chrysotile.getUtils().commandsEmbed(false, message));
        }

        purgeExpiredSessions();
        String sessionId = UUID.randomUUID().toString();
        MemberPageSession session = new MemberPageSession(members, guildId, event.getUser().getId(),
                event.getInteraction().getChannelId());
        sessions.put(sessionId, session);

        return event.reply()
                .withEmbeds(buildEmbed(session))
                .withComponents(buildButtons(sessionId, session));
    }

    private void initPaginationListener() {
        chrysotile.getGateway().on(ButtonInteractionEvent.class, event -> {
            String customId = event.getCustomId();
            if (!customId.startsWith(CUSTOM_ID_PREFIX)) {
                return Mono.empty();
            }
            String[] parts = customId.split(":");
            if (parts.length != 3) {
                return Mono.empty();
            }

            String sessionId = parts[1];
            MemberPageSession session = sessions.get(sessionId);
            if (session == null || session.isExpired()) {
                sessions.remove(sessionId);
                return event.reply()
                        .withEmbeds(chrysotile.getUtils().commandsEmbed(false,
                                "This member list has expired. Please run /debug listdbmembers again."))
                        .withEphemeral(true);
            }
            if (!session.requesterId().equals(event.getUser().getId())
                    || !session.channelId().equals(event.getInteraction().getChannelId())) {
                return event.reply()
                        .withEmbeds(chrysotile.getUtils().commandsEmbed(false,
                                "Only the command author can use these buttons."))
                        .withEphemeral(true);
            }

            int newPage = session.page();
            if (parts[2].equals("prev")) {
                newPage = Math.max(0, newPage - 1);
            } else if (parts[2].equals("next")) {
                newPage = Math.min(session.totalPages() - 1, newPage + 1);
            } else {
                return Mono.empty();
            }
            session.setPage(newPage);

            return event.edit()
                    .withEmbeds(buildEmbed(session))
                    .withComponents(buildButtons(sessionId, session));
        }).subscribe();
    }

    private EmbedCreateSpec buildEmbed(MemberPageSession session) {
        int start = session.page() * MEMBERS_PER_PAGE;
        int end = Math.min(start + MEMBERS_PER_PAGE, session.members().size());
        List<GuildMemberDTO> pageMembers = session.members().subList(start, end);

        String guildName = "";
        if (session.guildFilter() != null) {
            Guild guild = chrysotile.getGateway().getGuildById(Snowflake.of(session.guildFilter())).block();
            if (guild == null) {
                guildName += " | `" + session.guildFilter() + "`";
            } else {
                guildName += " | `" + guild.getName() + "`";
            }
        }


        EmbedCreateSpec.Builder builder = EmbedCreateSpec.builder()
                .color(Color.VIVID_VIOLET)
                .title("Guild members in database")
                .description((session.guildFilter() == null
                        ? "All servers" : "Server:" + guildName)
                        + " | Total: " + session.members().size() + " members");

        StringBuilder field = new StringBuilder();
        int fieldCount = 0;
        for (GuildMemberDTO member : pageMembers) {
            String line = formatMember(member, session.guildFilter());
            if (field.length() + line.length() > MAX_FIELD_LENGTH) {
                builder.addField(fieldCount == 0 ? "Members" : "Members (cont.)", field.toString(), false);
                field.setLength(0);
                fieldCount++;
            }
            field.append(line);
        }
        if (!field.isEmpty()) {
            builder.addField(fieldCount == 0 ? "Members" : "Members (cont.)", field.toString(), false);
        }

        return builder.footer("Page " + (session.page() + 1) + " / " + session.totalPages(), null).build();
    }

    private String formatMember(GuildMemberDTO member, Long guildFilter) {

        String line = "- <@" + member.getUserId().asString() + ">";
        if (guildFilter == null) {
            Guild guild = chrysotile.getGateway().getGuildById(member.getGuildId()).block();
            if (guild == null){
                line += " | `" + member.getGuildId().asString() + "`";
            }else {
                line += " | `" + guild.getName() + "`";
            }
        }
        Instant joinDate = member.getJoinDate();
        if (joinDate != null) {
            line += " | <t:" + joinDate.getEpochSecond() + ":D>";
        }
        return line + "\n";
    }

    private List<TopLevelMessageComponent> buildButtons(String sessionId, MemberPageSession session) {
        if (session.totalPages() <= 1) {
            return List.of();
        }
        return List.of(ActionRow.of(
                Button.secondary(customId(sessionId, "prev"), "Previous").disabled(session.page() == 0),
                Button.secondary(customId(sessionId, "next"), "Next")
                        .disabled(session.page() >= session.totalPages() - 1)
        ));
    }

    private String customId(String sessionId, String action) {
        return CUSTOM_ID_PREFIX + sessionId + ":" + action;
    }

    private void purgeExpiredSessions() {
        sessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }

    private static final class MemberPageSession {
        private final List<GuildMemberDTO> members;
        private final Long guildFilter;
        private final Snowflake requesterId;
        private final Snowflake channelId;
        private final int totalPages;
        private final Instant expiresAt;
        private int page;

        private MemberPageSession(List<GuildMemberDTO> members, Long guildFilter,
                                  Snowflake requesterId, Snowflake channelId) {
            this.members = members;
            this.guildFilter = guildFilter;
            this.requesterId = requesterId;
            this.channelId = channelId;
            this.totalPages = Math.max(1, (members.size() + MEMBERS_PER_PAGE - 1) / MEMBERS_PER_PAGE);
            this.expiresAt = Instant.now().plusSeconds(SESSION_TTL_SECONDS);
        }

        private List<GuildMemberDTO> members() {
            return members;
        }

        private Long guildFilter() {
            return guildFilter;
        }

        private Snowflake requesterId() {
            return requesterId;
        }

        private Snowflake channelId() {
            return channelId;
        }

        private int totalPages() {
            return totalPages;
        }

        private int page() {
            return page;
        }

        private void setPage(int page) {
            this.page = page;
        }

        private boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

}
