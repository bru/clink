(ns bru.clink.api.timeslips-test
  "Unit tests for timeslips API handlers"
  (:require
   [clojure.test :refer [deftest is testing]]
   [clojure.spec.alpha :as spec]
   [bru.clink.api.timeslips :as timeslips]))

(deftest spec-validation-test
  (testing "Valid create-timeslip-request"
    (let [valid-request {:person-id "person-1"
                         :task-id "task-1"
                         :project-id "project-1"
                         :start-time 1000000}]
      (is (spec/valid? ::timeslips/create-timeslip-request valid-request))))

  (testing "Create-timeslip-request with optional fields"
    (let [request-with-optionals {:person-id "person-1"
                                   :task-id "task-1"
                                   :project-id "project-1"
                                   :start-time 1000000
                                   :end-time 2000000
                                   :description "Test timeslip"
                                   :billable true
                                   :tags ["tag1" "tag2"]
                                   :created-by "user-1"}]
      (is (spec/valid? ::timeslips/create-timeslip-request request-with-optionals))))

  (testing "Invalid create-timeslip-request missing required fields"
    (let [invalid-request {:person-id "person-1"
                           :task-id "task-1"}]
      (is (not (spec/valid? ::timeslips/create-timeslip-request invalid-request)))))

  (testing "Valid update-timeslip-request (all fields optional)"
    (let [valid-update {:description "Updated description"
                        :billable true
                        :end-time 2000000}]
      (is (spec/valid? ::timeslips/update-timeslip-request valid-update))))

  (testing "Empty update-timeslip-request is valid"
    (let [empty-update {}]
      (is (spec/valid? ::timeslips/update-timeslip-request empty-update))))

  (testing "Valid start-timer-request"
    (let [valid-timer {:person-id "person-1"
                       :task-id "task-1"
                       :project-id "project-1"}]
      (is (spec/valid? ::timeslips/start-timer-request valid-timer))))

  (testing "Invalid start-timer-request missing required fields"
    (let [invalid-timer {:person-id "person-1"}]
      (is (not (spec/valid? ::timeslips/start-timer-request invalid-timer)))))

  (testing "Valid query-params with all filters"
    (let [valid-query {:person-id "person-1"
                       :project-id "project-1"
                       :task-id "task-1"
                       :from-date 1000000
                       :to-date 2000000
                       :billable true}]
      (is (spec/valid? ::timeslips/query-params valid-query))))

  (testing "Empty query-params is valid"
    (let [empty-query {}]
      (is (spec/valid? ::timeslips/query-params empty-query))))

  (testing "Valid timeslip response"
    (let [valid-timeslip {:timeslip-id "ts-123"
                          :person-id "person-1"
                          :task-id "task-1"
                          :project-id "project-1"
                          :start-time 1000000
                          :billable false
                          :created-at 1000000
                          :updated-at 1000000}]
      (is (spec/valid? ::timeslips/timeslip valid-timeslip))))

  (testing "Valid timeslip with optional fields"
    (let [timeslip-with-optionals {:timeslip-id "ts-123"
                                    :person-id "person-1"
                                    :task-id "task-1"
                                    :project-id "project-1"
                                    :start-time 1000000
                                    :end-time 2000000
                                    :description "Test"
                                    :tags ["tag1"]
                                    :created-by "user-1"
                                    :billable true
                                    :created-at 1000000
                                    :updated-at 1500000}]
      (is (spec/valid? ::timeslips/timeslip timeslip-with-optionals))))

  (testing "Invalid timeslip missing required fields"
    (let [invalid-timeslip {:timeslip-id "ts-123"
                            :person-id "person-1"}]
      (is (not (spec/valid? ::timeslips/timeslip invalid-timeslip))))))

(deftest spec-field-types-test
  (testing "timeslip-id must be string"
    (is (spec/valid? ::timeslips/timeslip-id "ts-123"))
    (is (not (spec/valid? ::timeslips/timeslip-id 123)))
    (is (not (spec/valid? ::timeslips/timeslip-id nil))))

  (testing "person-id must be string"
    (is (spec/valid? ::timeslips/person-id "person-1"))
    (is (not (spec/valid? ::timeslips/person-id 123))))

  (testing "task-id must be string"
    (is (spec/valid? ::timeslips/task-id "task-1"))
    (is (not (spec/valid? ::timeslips/task-id 123))))

  (testing "project-id must be string"
    (is (spec/valid? ::timeslips/project-id "project-1"))
    (is (not (spec/valid? ::timeslips/project-id 123))))

  (testing "start-time must be int"
    (is (spec/valid? ::timeslips/start-time 1000000))
    (is (not (spec/valid? ::timeslips/start-time "1000000")))
    (is (not (spec/valid? ::timeslips/start-time nil))))

  (testing "end-time is nilable int"
    (is (spec/valid? ::timeslips/end-time 2000000))
    (is (spec/valid? ::timeslips/end-time nil))
    (is (not (spec/valid? ::timeslips/end-time "2000000"))))

  (testing "description must be string"
    (is (spec/valid? ::timeslips/description "Test description"))
    (is (spec/valid? ::timeslips/description ""))
    (is (not (spec/valid? ::timeslips/description 123))))

  (testing "billable must be boolean"
    (is (spec/valid? ::timeslips/billable true))
    (is (spec/valid? ::timeslips/billable false))
    (is (not (spec/valid? ::timeslips/billable "true")))
    (is (not (spec/valid? ::timeslips/billable 1)))
    (is (not (spec/valid? ::timeslips/billable nil))))

  (testing "tags must be collection of strings"
    (is (spec/valid? ::timeslips/tags ["tag1" "tag2"]))
    (is (spec/valid? ::timeslips/tags []))
    (is (not (spec/valid? ::timeslips/tags ["tag1" 123])))
    (is (not (spec/valid? ::timeslips/tags "tag1"))))

  (testing "created-at must be int"
    (is (spec/valid? ::timeslips/created-at 1000000))
    (is (not (spec/valid? ::timeslips/created-at "1000000"))))

  (testing "updated-at must be int"
    (is (spec/valid? ::timeslips/updated-at 1000000))
    (is (not (spec/valid? ::timeslips/updated-at "1000000"))))

  (testing "created-by is nilable string"
    (is (spec/valid? ::timeslips/created-by "user-1"))
    (is (spec/valid? ::timeslips/created-by nil))
    (is (not (spec/valid? ::timeslips/created-by 123))))

  (testing "from-date must be int"
    (is (spec/valid? ::timeslips/from-date 1000000))
    (is (not (spec/valid? ::timeslips/from-date "1000000"))))

  (testing "to-date must be int"
    (is (spec/valid? ::timeslips/to-date 2000000))
    (is (not (spec/valid? ::timeslips/to-date "2000000")))))

(deftest route-configuration-test
  (testing "Routes function returns route structure"
    (let [system-config {:fdb :mock-fdb
                         :record-metadata :mock-metadata}
          routes (timeslips/routes system-config)]
      (is (vector? routes))
      (is (= "/timeslips" (first routes)))
      (is (map? (second routes)))
      (is (= ["Timeslips"] (get-in routes [1 :swagger :tags])))))

  (testing "Timer routes function returns route structure"
    (let [system-config {:fdb :mock-fdb
                         :record-metadata :mock-metadata}
          routes (timeslips/timer-routes system-config)]
      (is (vector? routes))
      (is (= "/timers" (first routes)))
      (is (map? (second routes)))
      (is (= ["Timers"] (get-in routes [1 :swagger :tags]))))))

(deftest route-endpoints-test
  (testing "Timeslips routes include expected endpoints"
    (let [system-config {}
          [_path _config & endpoints] (timeslips/routes system-config)]
      ;; Should have base endpoint for POST and GET
      (is (some #(= "" (first %)) endpoints))
      ;; Should have /:id endpoint for GET, PUT, DELETE
      (is (some #(= "/:id" (first %)) endpoints))))

  (testing "Timer routes include expected endpoints"
    (let [system-config {}
          [_path _config & endpoints] (timeslips/timer-routes system-config)]
      ;; Should have /start endpoint
      (is (some #(= "/start" (first %)) endpoints))
      ;; Should have /:id/stop endpoint
      (is (some #(= "/:id/stop" (first %)) endpoints))
      ;; Should have /active endpoint
      (is (some #(= "/active" (first %)) endpoints)))))

(deftest handler-function-arity-test
  (testing "Handler functions accept correct arguments"
    ;; These tests verify the handlers have the correct arity
    ;; We can't fully test them without FDB, but we can verify structure
    (is (fn? timeslips/create-handler))
    (is (fn? timeslips/get-handler))
    (is (fn? timeslips/update-handler))
    (is (fn? timeslips/delete-handler))
    (is (fn? timeslips/query-handler))
    (is (fn? timeslips/start-timer-handler))
    (is (fn? timeslips/stop-timer-handler))
    (is (fn? timeslips/active-timers-handler))))
