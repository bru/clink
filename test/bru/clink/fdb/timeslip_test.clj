(ns bru.clink.fdb.timeslip-test
  "Unit tests for timeslip proto conversion and data transformation"
  (:require
   [clojure.test :refer [deftest is testing]]
   [bru.clink.fdb.timeslip :as timeslip])
  (:import
   [bru.clink.timeslip TimeslipProto$Timeslip]))

(deftest proto->map-test
  (testing "Convert protobuf message to Clojure map"
    (let [proto (-> (TimeslipProto$Timeslip/newBuilder)
                    (.setTimeslipId "ts-123")
                    (.setPersonId "person-1")
                    (.setTaskId "task-1")
                    (.setProjectId "project-1")
                    (.setStartTime 1000000)
                    (.setEndTime 2000000)
                    (.setDescription "Test timeslip")
                    (.setBillable true)
                    (.addTags "tag1")
                    (.addTags "tag2")
                    (.setCreatedAt 1000000)
                    (.setUpdatedAt 1500000)
                    (.setCreatedBy "user-1")
                    (.build))
          result (timeslip/proto->map proto)]
      (is (= "ts-123" (:timeslip-id result)))
      (is (= "person-1" (:person-id result)))
      (is (= "task-1" (:task-id result)))
      (is (= "project-1" (:project-id result)))
      (is (= 1000000 (:start-time result)))
      (is (= 2000000 (:end-time result)))
      (is (= "Test timeslip" (:description result)))
      (is (true? (:billable result)))
      (is (= ["tag1" "tag2"] (:tags result)))
      (is (= 1000000 (:created-at result)))
      (is (= 1500000 (:updated-at result)))
      (is (= "user-1" (:created-by result)))))

  (testing "Convert protobuf with optional fields missing"
    (let [proto (-> (TimeslipProto$Timeslip/newBuilder)
                    (.setTimeslipId "ts-456")
                    (.setPersonId "person-2")
                    (.setTaskId "task-2")
                    (.setProjectId "project-2")
                    (.setStartTime 1000000)
                    (.setCreatedAt 1000000)
                    (.setUpdatedAt 1000000)
                    (.build))
          result (timeslip/proto->map proto)]
      (is (= "ts-456" (:timeslip-id result)))
      (is (nil? (:end-time result)) "end-time should be nil when not set")
      (is (= "" (:description result)) "description defaults to empty string")
      (is (false? (:billable result)) "billable defaults to false")
      (is (= [] (:tags result)) "tags should be empty vector when none added")
      (is (nil? (:created-by result)) "created-by should be nil when not set")))

  (testing "Convert protobuf with end-time = 0 (active timer)"
    (let [proto (-> (TimeslipProto$Timeslip/newBuilder)
                    (.setTimeslipId "ts-789")
                    (.setPersonId "person-3")
                    (.setTaskId "task-3")
                    (.setProjectId "project-3")
                    (.setStartTime 1000000)
                    (.setEndTime 0)
                    (.setCreatedAt 1000000)
                    (.setUpdatedAt 1000000)
                    (.build))
          result (timeslip/proto->map proto)]
      (is (= 0 (:end-time result)) "end-time = 0 indicates active timer"))))

(deftest map->proto-builder-test
  (testing "Convert Clojure map to protobuf builder with all fields"
    (let [data {:timeslip-id "ts-123"
                :person-id "person-1"
                :task-id "task-1"
                :project-id "project-1"
                :start-time 1000000
                :end-time 2000000
                :description "Test timeslip"
                :billable true
                :tags ["tag1" "tag2"]
                :created-at 1000000
                :updated-at 1500000
                :created-by "user-1"}
          builder (timeslip/map->proto-builder data)
          proto (.build builder)]
      (is (= "ts-123" (.getTimeslipId proto)))
      (is (= "person-1" (.getPersonId proto)))
      (is (= "task-1" (.getTaskId proto)))
      (is (= "project-1" (.getProjectId proto)))
      (is (= 1000000 (.getStartTime proto)))
      (is (= 2000000 (.getEndTime proto)))
      (is (= "Test timeslip" (.getDescription proto)))
      (is (.getBillable proto))
      (is (= ["tag1" "tag2"] (vec (.getTagsList proto))))
      (is (= 1000000 (.getCreatedAt proto)))
      (is (= 1500000 (.getUpdatedAt proto)))
      (is (= "user-1" (.getCreatedBy proto)))))

  (testing "Convert map with minimal required fields"
    (let [data {:timeslip-id "ts-456"
                :person-id "person-2"
                :task-id "task-2"
                :project-id "project-2"
                :start-time 1000000
                :created-at 1000000
                :updated-at 1000000}
          builder (timeslip/map->proto-builder data)
          proto (.build builder)]
      (is (= "ts-456" (.getTimeslipId proto)))
      (is (= "person-2" (.getPersonId proto)))
      (is (= "task-2" (.getTaskId proto)))
      (is (= "project-2" (.getProjectId proto)))
      (is (= 1000000 (.getStartTime proto)))
      (is (false? (.hasEndTime proto)) "end-time should not be set")
      (is (false? (.getBillable proto)) "billable defaults to false")
      (is (empty? (.getTagsList proto)) "tags should be empty")))

  (testing "Convert map with billable = false explicitly"
    (let [data {:timeslip-id "ts-789"
                :person-id "person-3"
                :task-id "task-3"
                :project-id "project-3"
                :start-time 1000000
                :billable false
                :created-at 1000000
                :updated-at 1000000}
          builder (timeslip/map->proto-builder data)
          proto (.build builder)]
      (is (false? (.getBillable proto)))))

  (testing "Convert map with empty tags list"
    (let [data {:timeslip-id "ts-999"
                :person-id "person-4"
                :task-id "task-4"
                :project-id "project-4"
                :start-time 1000000
                :tags []
                :created-at 1000000
                :updated-at 1000000}
          builder (timeslip/map->proto-builder data)
          proto (.build builder)]
      (is (empty? (.getTagsList proto))))))

(deftest round-trip-conversion-test
  (testing "Map -> Proto -> Map conversion preserves data"
    (let [original-data {:timeslip-id "ts-round-trip"
                         :person-id "person-test"
                         :task-id "task-test"
                         :project-id "project-test"
                         :start-time 1000000
                         :end-time 2000000
                         :description "Round trip test"
                         :billable true
                         :tags ["tag1" "tag2" "tag3"]
                         :created-at 1000000
                         :updated-at 1500000
                         :created-by "test-user"}
          proto (-> original-data
                    timeslip/map->proto-builder
                    .build)
          converted-data (timeslip/proto->map proto)]
      (is (= (:timeslip-id original-data) (:timeslip-id converted-data)))
      (is (= (:person-id original-data) (:person-id converted-data)))
      (is (= (:task-id original-data) (:task-id converted-data)))
      (is (= (:project-id original-data) (:project-id converted-data)))
      (is (= (:start-time original-data) (:start-time converted-data)))
      (is (= (:end-time original-data) (:end-time converted-data)))
      (is (= (:description original-data) (:description converted-data)))
      (is (= (:billable original-data) (:billable converted-data)))
      (is (= (:tags original-data) (:tags converted-data)))
      (is (= (:created-at original-data) (:created-at converted-data)))
      (is (= (:updated-at original-data) (:updated-at converted-data)))
      (is (= (:created-by original-data) (:created-by converted-data)))))

  (testing "Round trip with minimal fields"
    (let [original-data {:timeslip-id "ts-minimal"
                         :person-id "person-min"
                         :task-id "task-min"
                         :project-id "project-min"
                         :start-time 1000000
                         :created-at 1000000
                         :updated-at 1000000}
          proto (-> original-data
                    timeslip/map->proto-builder
                    .build)
          converted-data (timeslip/proto->map proto)]
      (is (= (:timeslip-id original-data) (:timeslip-id converted-data)))
      (is (= (:person-id original-data) (:person-id converted-data)))
      (is (nil? (:end-time converted-data)))
      (is (= [] (:tags converted-data))))))
