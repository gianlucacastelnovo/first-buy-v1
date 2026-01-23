package com.crypto.bot.roll;

import com.crypto.bot.model.*;

import java.util.*;

public class RollHandler {

    public static void rollDaily(Portfolio pf,
                                 List<EquitySnapshot> equity,
                                 List<ClosedTrade> archiveClosed) {

        archiveClosed.addAll(pf.closed);

        pf.closed.clear();
        equity.clear();
    }
}
