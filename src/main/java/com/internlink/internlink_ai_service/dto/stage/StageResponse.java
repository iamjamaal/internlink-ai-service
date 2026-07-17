package com.internlink.internlink_ai_service.dto.stage;

import com.internlink.internlink_ai_service.entity.PipelineStage;

public class StageResponse {

    private final Long id;
    private final int stageOrder;
    private final String name;
    private final String type;

    public StageResponse(PipelineStage stage) {
        this.id = stage.getId();
        this.stageOrder = stage.getStageOrder();
        this.name = stage.getName();
        this.type = stage.getType().name();
    }

    public Long getId() {
        return id;
    }

    public int getStageOrder() {
        return stageOrder;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }
}
