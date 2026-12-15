package live.qsmc.quipt.core.charity.el;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.files.ExtraLifeConfig;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.core.data.JsonSerializable;
import live.qsmc.quipt.core.utils.net.NetworkUtils;
import org.json.JSONArray;

import java.io.FileNotFoundException;
import java.net.http.HttpResponse;


public class ExtraLifeParticipant implements JsonSerializable {

    public double fundraisingGoal;
    public String eventName;
    public boolean hasActivityTracking;
    public boolean isTeamCoCaptain;
    public long participantID;
    public String teamName;
    public boolean streamIsLive;
    public int numIncentives;
    public double sumActivityUnits;
    public String streamingPlatform;
    public double activityGoal;
    public boolean isCustomAvatarImage;
    public String displayName;
    public double sumDonations;
    public int eventID;
    public String createdDateUTC;
    public int numMilestones;
    public String participantTypeCode;
    public String avatarImageURL;
    public int teamID;
    public boolean isTeamCaptain;
    public boolean streamIsEnabled;
    public double sumPledges;
    public String streamingChannel;
    public int numDonations;
}