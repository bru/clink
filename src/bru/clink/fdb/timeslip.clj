(ns bru.clink.fdb.timeslip
  "Timeslip CRUD operations using FoundationDB Record Layer"
  (:import
   [bru.clink.timeslip TimeslipProto$Timeslip]
   [com.apple.foundationdb.tuple Tuple]
   [com.apple.foundationdb.record.query RecordQuery]
   [com.apple.foundationdb.record.query.expressions Query]
   [com.google.protobuf DynamicMessage]))

(defn proto->map
  "Convert Protobuf Timeslip message to Clojure map.
   Handles both typed TimeslipProto$Timeslip and DynamicMessage."
  [proto]
  ;; Convert DynamicMessage to typed message if needed
  (let [^TimeslipProto$Timeslip typed-proto
        (if (instance? DynamicMessage proto)
          (TimeslipProto$Timeslip/parseFrom (.toByteArray ^DynamicMessage proto))
          proto)]
    {:timeslip-id (.getTimeslipId typed-proto)
     :person-id (.getPersonId typed-proto)
     :task-id (.getTaskId typed-proto)
     :project-id (.getProjectId typed-proto)
     :start-time (.getStartTime typed-proto)
     :end-time (when (.hasEndTime typed-proto) (.getEndTime typed-proto))
     :description (.getDescription typed-proto)
     :billable (.getBillable typed-proto)
     :tags (vec (.getTagsList typed-proto))
     :created-at (.getCreatedAt typed-proto)
     :updated-at (.getUpdatedAt typed-proto)
     :created-by (when (.hasCreatedBy typed-proto) (.getCreatedBy typed-proto))}))

(defn map->proto-builder
  "Convert Clojure map to Protobuf Timeslip builder"
  [timeslip-data]
  (let [builder (TimeslipProto$Timeslip/newBuilder)]
    (when (:timeslip-id timeslip-data)
      (.setTimeslipId builder (:timeslip-id timeslip-data)))
    (when (:person-id timeslip-data)
      (.setPersonId builder (:person-id timeslip-data)))
    (when (:task-id timeslip-data)
      (.setTaskId builder (:task-id timeslip-data)))
    (when (:project-id timeslip-data)
      (.setProjectId builder (:project-id timeslip-data)))
    (when (:start-time timeslip-data)
      (.setStartTime builder (:start-time timeslip-data)))
    (when (:end-time timeslip-data)
      (.setEndTime builder (:end-time timeslip-data)))
    (when (:description timeslip-data)
      (.setDescription builder (:description timeslip-data)))
    (when (contains? timeslip-data :billable)
      (.setBillable builder (:billable timeslip-data)))
    (doseq [tag (:tags timeslip-data)]
      (.addTags builder tag))
    (when (:created-at timeslip-data)
      (.setCreatedAt builder (:created-at timeslip-data)))
    (when (:updated-at timeslip-data)
      (.setUpdatedAt builder (:updated-at timeslip-data)))
    (when (:created-by timeslip-data)
      (.setCreatedBy builder (:created-by timeslip-data)))
    builder))

(defn create-timeslip
  "Create a new timeslip in the record store.
   Returns the created timeslip as a Clojure map."
  [store timeslip-data]
  (let [now (System/currentTimeMillis)
        data (merge {:created-at now
                     :updated-at now
                     :start-time now
                     :billable false}
                    timeslip-data)
        builder (map->proto-builder data)
        record (.build builder)]
    (.saveRecord store record)
    (proto->map record)))

(defn get-timeslip
  "Retrieve a timeslip by ID.
   Returns the timeslip as a Clojure map, or nil if not found."
  [store timeslip-id]
  (when-let [stored-record (.loadRecord store (Tuple/from (into-array Object [timeslip-id])))]
    (-> stored-record
        (.getRecord)
        (proto->map))))

(defn update-timeslip
  "Update an existing timeslip.
   Returns the updated timeslip as a Clojure map, or nil if not found."
  [store timeslip-id updates]
  (when-let [stored-record (.loadRecord store (Tuple/from (into-array Object [timeslip-id])))]
    (let [existing (.getRecord stored-record)
          ;; Convert DynamicMessage to typed message if needed
          ^TimeslipProto$Timeslip typed-existing
          (if (instance? DynamicMessage existing)
            (TimeslipProto$Timeslip/parseFrom (.toByteArray ^DynamicMessage existing))
            existing)
          builder (.toBuilder typed-existing)
          now (System/currentTimeMillis)]

      (when (:end-time updates)
        (.setEndTime builder (:end-time updates)))
      (when (:description updates)
        (.setDescription builder (:description updates)))
      (when (contains? updates :billable)
        (.setBillable builder (:billable updates)))
      (when (:task-id updates)
        (.setTaskId builder (:task-id updates)))
      (when (:project-id updates)
        (.setProjectId builder (:project-id updates)))

      ;; Clear existing tags and add new ones if provided
      (when (:tags updates)
        (.clearTags builder)
        (doseq [tag (:tags updates)]
          (.addTags builder tag)))

      (.setUpdatedAt builder now)

      (let [updated (.build builder)]
        (.saveRecord store updated)
        (proto->map updated)))))

(defn delete-timeslip
  "Delete a timeslip by ID.
   Returns true if deleted, false if not found."
  [store timeslip-id]
  (boolean (.deleteRecord store (Tuple/from (into-array Object [timeslip-id])))))

(defn start-timer
  "Start a new timer (timeslip without end time).
   Returns the created timer as a Clojure map."
  [store timer-data]
  (let [now (System/currentTimeMillis)]
    (create-timeslip store
                     (assoc timer-data
                            :start-time now
                            :end-time 0))))

(defn stop-timer
  "Stop an active timer by setting end time to now.
   Returns the updated timeslip, or nil if not found."
  [store timeslip-id]
  (update-timeslip store timeslip-id
                   {:end-time (System/currentTimeMillis)}))

(defn get-active-timers
  "Get all timers that don't have an end time (end_time = 0).
   Returns a vector of timeslips as Clojure maps."
  [store]
  (let [query (-> (RecordQuery/newBuilder)
                  (.setRecordType "Timeslip")
                  (.setFilter (.equalsValue (Query/field "end_time") 0))
                  (.build))
        cursor (.executeQuery store query)]
    (->> (.asList cursor)
         (.join)
         (map #(proto->map (.getRecord %)))
         (vec))))
