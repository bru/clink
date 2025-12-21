(ns bru.clink.fdb.metadata
  "FoundationDB Record Layer metadata builder with indexes for timeslips"
  (:import
   [com.apple.foundationdb.record RecordMetaData]
   [com.apple.foundationdb.record.metadata Index Key$Expressions]
   [com.apple.foundationdb.record.metadata.expressions ThenKeyExpression]
   [bru.clink.timeslip TimeslipProto]))

(defn build-timeslip-metadata
  "Build Record Layer metadata with indexes for timeslips.
   Returns RecordMetaData object configured with:
   - person_start_time: composite index for querying by person and date range
   - project_start_time: composite index for querying by project and date range
   - active_timers: index for finding active timers (end_time = 0)
   - task_index: index for querying by task"
  []
  (let [builder (-> (RecordMetaData/newBuilder)
                    (.setRecords (TimeslipProto/getDescriptor)))]

    ;; Add composite index for person + start_time queries
    (.addIndex builder "Timeslip"
               (Index. "person_start_time"
                       (ThenKeyExpression. (java.util.List/of
                                            (Key$Expressions/field "person_id")
                                            (Key$Expressions/field "start_time")))))

    ;; Add composite index for project + start_time queries
    (.addIndex builder "Timeslip"
               (Index. "project_start_time"
                       (ThenKeyExpression. (java.util.List/of
                                            (Key$Expressions/field "project_id")
                                            (Key$Expressions/field "start_time")))))

    ;; Add index for active timers (end_time = 0 or not set)
    (.addIndex builder "Timeslip"
               (Index. "active_timers"
                       (Key$Expressions/field "end_time")))

    ;; Add index for task queries
    (.addIndex builder "Timeslip"
               (Index. "task_index"
                       (Key$Expressions/field "task_id")))

    ;; Build and return metadata
    (.build builder)))
