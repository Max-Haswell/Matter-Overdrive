package matteroverdrive.init;

import matteroverdrive.api.dialog.IDialogRegistry;
import matteroverdrive.dialog.DialogMessage;

/** Legacy dialog chain for the Trade Route contract. */
public final class MatterOverdriveTradeRouteDialogs {
    public static DialogMessage tradeRouteQuestStart;
    public static DialogMessage tradeRouteQuestEnd;

    private MatterOverdriveTradeRouteDialogs() {
    }

    public static void init(IDialogRegistry registry) {
        tradeRouteQuestStart = new DialogMessage();
        tradeRouteQuestStart.loadMessageFromLocalization("dialog.mad_scientist.trade_route_quest.0.line");
        tradeRouteQuestStart.loadQuestionFromLocalization("dialog.mad_scientist.trade_route_quest.0.question");

        tradeRouteQuestEnd = new DialogMessage();
        tradeRouteQuestEnd.loadMessageFromLocalization("dialog.mad_scientist.trade_route_quest.1.line");
        tradeRouteQuestEnd.loadQuestionFromLocalization("dialog.mad_scientist.trade_route_quest.1.question");
        tradeRouteQuestEnd.addOption(MatterOverdriveDialogs.backHomeMessage);

        tradeRouteQuestStart.addOption(tradeRouteQuestEnd);
        registry.registerMessage(tradeRouteQuestStart);
        registry.registerMessage(tradeRouteQuestEnd);
    }
}
