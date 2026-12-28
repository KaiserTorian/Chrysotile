package at.kaisertorian.chrysotile;

import at.kaisertorian.chrysotile.dto.GuildMemberDTO;
import discord4j.core.GatewayDiscordClient;
import discord4j.core.object.entity.Guild;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

public class GuildMemberManager {
    private final Chrysotile chrysotile;
    public GuildMemberManager(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;

        addAllMambers();

    }

//  TODO: Delete members that left a server.
    private void addAllMambers(){
        List<GuildMemberDTO> guildMemberDTOs = new ArrayList<>();
        GatewayDiscordClient gateway = chrysotile.getGateway();
        List<Guild> guilds = gateway.getGuilds().collectList().block();

        for (Guild guild : guilds) {
            guild.requestMembers().doOnNext(member -> {
                        GuildMemberDTO guildMemberDTO = new GuildMemberDTO();

                        guildMemberDTO.setGuildId(member.getGuildId());
                        guildMemberDTO.setUserId(member.getId());
                        guildMemberDTO.setJoinDate(member.getJoinTime().orElse(null));

                        guildMemberDTOs.add(guildMemberDTO);
        }).blockLast();}

        chrysotile.getDataBaseManager().getGuildMemberDAO().insertGuildMembers(guildMemberDTOs);
    }



    private Publisher<?> onMemberJoin(){
        return Mono.empty();
    }

    private Publisher<?> onMemberLeave(){
        return Mono.empty();
    }

}
