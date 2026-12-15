package live.qsmc.quipt.core.charity.el;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.config.files.ExtraLifeConfig;
import live.qsmc.quipt.core.data.JsonSerializable;
import live.qsmc.quipt.core.utils.net.ApiResponse;
import live.qsmc.quipt.core.utils.net.HttpConfig;
import live.qsmc.quipt.core.utils.net.HttpHeaders;
import live.qsmc.quipt.core.utils.net.NetworkUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class ExtraLifeClient {

    private final HttpConfig GET;
    private final String endpoint;
    private final long team;


    public ExtraLifeClient(String endpoint, long team, String etag) {
        GET = HttpConfig.defaults(HttpHeaders.ETAG(etag));
        this.endpoint = endpoint;
        this.team = team;
    }

    public ExtraLifeClient(ExtraLifeConfig config) {
        GET = HttpConfig.defaults(HttpHeaders.ETAG(config.etag));
        this.endpoint = config.api_endpoint;
        this.team = config.team_id;
    }
    public ApiResponse<List<ExtraLifeParticipant>> participants() {
        HttpResponse<String> response = NetworkUtils.get(GET, endpoint + "teams/" + team + "/participants");
        if (response.statusCode() != 200 && response.statusCode() != 304) {
            Quipt.INSTANCE.logger().error("ExtraLifeClient", "Failed to fetch participants data: " + response.statusCode() + " - " + response.body());
            return new ApiResponse<>(ApiResponse.Status.FAILURE, null);
        }
        List<ExtraLifeParticipant> participants = new ArrayList<>();
        JSONArray array = new JSONArray( response.body());
        for(int i=0; i<array.length(); i++) {
            ExtraLifeParticipant participant = new ExtraLifeParticipant();
            participant.fromJson(array.getJSONObject(i));
            participants.add(participant);
        }
        return new ApiResponse<>(ApiResponse.Status.SUCCESS, participants);
    }

    public ApiResponse<List<ExtraLifeIncentive>> incentives(){
        HttpResponse<String> response = NetworkUtils.get(GET, endpoint + "teams/" + team + "/incentives");
        return check(response);
    }

    public ApiResponse<List<ExtraLifeIncentive>> incentives(long participantId){
        HttpResponse<String> response = NetworkUtils.get(GET, endpoint + "participants/" + participantId + "/incentives");
        return check(response);
    }

    private ApiResponse<List<ExtraLifeIncentive>> check(HttpResponse<String> response) {
        if (response.statusCode() != 200 && response.statusCode() != 304) {
            Quipt.INSTANCE.logger().error("ExtraLifeClient", "Failed to fetch incentives data: " + response.statusCode() + " - " + response.body());
            return new ApiResponse<>(ApiResponse.Status.FAILURE, null);
        }
        return new ApiResponse<>(ApiResponse.Status.SUCCESS, incentives(response));
    }

    private List<ExtraLifeIncentive> incentives(HttpResponse<String> response){

        List<ExtraLifeIncentive> incentives = new ArrayList<>();
        JSONArray array = new JSONArray( response.body());
        for(int i=0; i<array.length(); i++) {
            ExtraLifeIncentive incentive = new ExtraLifeIncentive();
            incentive.fromJson(array.getJSONObject(i));
            incentives.add(incentive);
        }
        return incentives;
    }


    public ApiResponse<Team> team() {

        HttpResponse<String> response = NetworkUtils.get(GET, endpoint + "teams/" + team);
        if (response.statusCode() != 200 && response.statusCode() != 304) {
            Quipt.INSTANCE.logger().error("ExtraLifeClient", "Failed to fetch team data: " + response.statusCode() + " - " + response.body());
            return new ApiResponse<>(ApiResponse.Status.FAILURE, null);
        }
        Team teamData = new Team();
        teamData.fromJson(new JSONObject(response.body()));
        ApiResponse<Team> res = new ApiResponse<>(response.statusCode() == 200 ? ApiResponse.Status.SUCCESS : ApiResponse.Status.WARNING, teamData);
        res.etag = response.headers().firstValue("etag").orElse("");
        return res;
    }

    public ApiResponse<JSONArray> donations(int offset, int diff) {
        String url = endpoint + "teams/" + team + "/donations?limit=" + (diff) + (offset > 0 ? "&offset=" + (offset + 1) : "");
        HttpResponse<String> donationsResponse = NetworkUtils.get(NetworkUtils.DEFAULT, url);
        if (donationsResponse.statusCode() != 200 && donationsResponse.statusCode() != 304) {
            Quipt.INSTANCE.logger().log("ExtraLifeClient", "Failed to fetch donations: " + donationsResponse.statusCode() + " - " + donationsResponse.body());
            return new ApiResponse<>(ApiResponse.Status.FAILURE, null);
        }
        return new ApiResponse<>(donationsResponse.statusCode() == 200 ? ApiResponse.Status.SUCCESS : ApiResponse.Status.WARNING, new JSONArray(donationsResponse.body()));

    }

    public static class Team implements JsonSerializable {

        public int numParticipants;
        public double fundraisingGoal;
        public String eventName;
        public boolean hasActivityTracking;
        public String captainDisplayName;
        public boolean hasTeamOnlyDonations;
        public boolean isCustomAvatarImage;
        public String teamGroupNameData;
        public int eventID;
        public double sumDonations;
        public String createdDateUTC;
        public String teamGroupName;
        public long sourceTeamID;
        public String name;
        public int numMilestones;
        public String avatarImageURL;
        public long teamID;
        public double sumPledges;
        public int numDonations;

    }

}
