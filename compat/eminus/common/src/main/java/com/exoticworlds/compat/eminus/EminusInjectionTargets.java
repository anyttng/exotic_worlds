package com.exoticworlds.compat.eminus;

public final class EminusInjectionTargets {
    public static final String NODE_TABLE_GET = "Lcom/eminus/render/tree/node/NodeTable;get(J)Lcom/eminus/render/tree/node/TreeNode;";
    public static final String COVERAGE_PACK = "Lcom/eminus/cell/ColumnCoverage;pack(II)J";
    public static final String MESH_QUEUE_POLL = "Lcom/eminus/mesh/MeshQueue;poll()Lcom/eminus/mesh/MeshTask;";
    public static final String MESH_QUEUE_LEAD_TASK = "Lcom/eminus/mesh/MeshQueue;leadTask(JJ)V";
    public static final String MESH_LISTENER_MESHED = "Lcom/eminus/mesh/MeshListener;meshed(Lcom/eminus/mesh/output/CellMesh;J)V";
    public static final String MESH_LISTENER_FAILED = "Lcom/eminus/mesh/MeshListener;failed(JJ)V";
    public static final String MESH_SERVICE_FILL_REQUEST = "(JLcom/eminus/cell/cache/CellHandle;IJFZJZ)V";
    public static final String PIPELINE_SPEC_BUILDER = "(Lcom/eminus/gpu/Location;Lcom/eminus/gpu/Location;"
            + "Lcom/eminus/gpu/Location;)Lcom/eminus/gpu/pipeline/PipelineSpec$Builder;";

    private EminusInjectionTargets() {
    }
}
