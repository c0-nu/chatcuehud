package com.c0.chatcuehud.catalog;

/** 一覧の 1 件と手元の関係。 */
public enum State {
    /** 入れていない。 */
    NEW,
    /** 入れていて、一覧と同じ版。 */
    CURRENT,
    /** 入れていて、一覧の方が新しい。手元は編集していない。 */
    UPDATE,
    /** 手元で編集している。一覧は入れたときと同じ版。 */
    EDITED,
    /** 手元で編集していて、一覧の方も新しくなった。 */
    EDITED_UPDATE
}
