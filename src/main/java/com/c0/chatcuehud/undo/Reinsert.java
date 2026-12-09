package com.c0.chatcuehud.undo;

import com.c0.chatcuehud.config.Rule;

import java.util.ArrayList;
import java.util.List;

/** 削除したルールを元の位置（今のルール数を超えるなら末尾）に戻した新しい一覧を返す。名前の重複は呼び出し側で直す。 */
public final class Reinsert {
    private Reinsert() {}

    public static List<Rule> apply(List<Rule> rules, Rule rule, int index) {
        List<Rule> next = new ArrayList<>(rules);
        next.add(Math.max(0, Math.min(index, next.size())), rule);
        return next;
    }
}
