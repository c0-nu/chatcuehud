package com.c0.chatcuehud.share;

import java.util.List;

/** 読み込む前の確認に出す中身。 */
public record Reviewed(List<String> ruleNames, List<String> servers, String description, List<Warning> warnings) {
    public Reviewed {
        ruleNames = List.copyOf(ruleNames);
        servers = List.copyOf(servers);
        warnings = List.copyOf(warnings);
    }

    /** 注意があるときは、読み込み後すぐには ON にしないのを既定にする。 */
    public boolean enableByDefault() {
        return warnings.stream().noneMatch(Warning::risky);
    }
}
