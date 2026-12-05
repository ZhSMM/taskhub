package com.example.taskhub.modules.github.entity;

/**
 * 同步状态枚举：描述「本地任务」和「远端 Issue」当前处于什么关系。
 *
 * <p>在架构中的位置：modules/github 模块的数据层。
 *
 * <p>数据库里存的是枚举<b>名字</b>而不是序号，将来插入新状态也不会让历史数据错位。
 */
public enum GithubSyncState {

    /** 已建立对应关系，但内容还没同步过一次。 */
    LINKED("已关联"),

    /** 两边内容一致。 */
    SYNCED("已同步"),

    /** 本地有改动，远端还没有（需要 push）。 */
    LOCAL_AHEAD("待推送"),

    /** 远端有改动，本地还没有（需要 pull）。 */
    REMOTE_AHEAD("待拉取"),

    /** 两边都改过，需要人工决定保留哪一边。 */
    CONFLICT("有冲突");

    private final String label;

    GithubSyncState(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
