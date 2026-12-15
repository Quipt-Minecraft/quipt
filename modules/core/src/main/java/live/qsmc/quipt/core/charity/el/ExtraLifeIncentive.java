package live.qsmc.quipt.core.charity.el;

import live.qsmc.quipt.core.data.JsonSerializable;

public class ExtraLifeIncentive implements JsonSerializable {
    double amount;
    String description;
    String incentiveImageURL;
    int quantityClaimed;
    String fulfillmentNote;
    boolean isExternalIncentive;
    boolean isScheduled;
    boolean isActive;
    String incentiveID;
}
