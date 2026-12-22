package live.qsmc.quipt.core.charity.el;

import live.qsmc.quipt.core.data.JsonSerializable;

public class ExtraLifeIncentive implements JsonSerializable {
    public double amount;
    public String description;
    public String incentiveImageURL;
    public int quantityClaimed;
    public String fulfillmentNote;
    public boolean isExternalIncentive;
    public boolean isScheduled;
    public boolean isActive;
    public String incentiveID;
}
