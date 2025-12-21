(ns bru.clink.fdb.query
  "Query builder for timeslips with filtering support"
  (:require
   [bru.clink.fdb.timeslip :as timeslip])
  (:import
   [com.apple.foundationdb.record.query RecordQuery]
   [com.apple.foundationdb.record.query.expressions Query QueryComponent]))

(defn- build-filter
  "Build a QueryComponent filter from query parameters.
   Supports filtering by:
   - person-id: exact match
   - project-id: exact match
   - task-id: exact match
   - billable: boolean match
   - from-date: start_time >= value
   - to-date: start_time <= value

   Returns nil if no filters provided."
  [params]
  (let [filters (cond-> []
                  (:person-id params)
                  (conj (.equalsValue (Query/field "person_id") (:person-id params)))

                  (:project-id params)
                  (conj (.equalsValue (Query/field "project_id") (:project-id params)))

                  (:task-id params)
                  (conj (.equalsValue (Query/field "task_id") (:task-id params)))

                  (contains? params :billable)
                  (conj (.equalsValue (Query/field "billable") (:billable params)))

                  (:from-date params)
                  (conj (.greaterThanOrEquals (Query/field "start_time") (:from-date params)))

                  (:to-date params)
                  (conj (.lessThanOrEquals (Query/field "start_time") (:to-date params))))]
    (when (seq filters)
      (if (= 1 (count filters))
        (first filters)
        (Query/and (into-array QueryComponent filters))))))

(defn query-timeslips
  "Execute a query with filters on the record store.
   Returns a vector of timeslips as Clojure maps.

   Example query params:
   {:person-id \"person-1\"
    :from-date 1640000000000
    :to-date 1650000000000
    :billable true}"
  [store params]
  (let [query-builder (RecordQuery/newBuilder)
        _ (.setRecordType query-builder "Timeslip")
        filter (build-filter params)
        _ (when filter
            (.setFilter query-builder filter))
        query (.build query-builder)
        cursor (.executeQuery store query)]
    (->> (.asList cursor)
         (.join)
         (map #(timeslip/proto->map (.getRecord %)))
         (vec))))
