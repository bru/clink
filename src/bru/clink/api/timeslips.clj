(ns bru.clink.api.timeslips
  "Time tracking API endpoints for timeslips and timers"
  (:require
   [clojure.spec.alpha :as spec]
   [ring.util.response :refer [response not-found created]]
   [bru.clink.fdb.store :as store]
   [bru.clink.fdb.timeslip :as timeslip]
   [bru.clink.fdb.query :as query]))

(spec/def ::timeslip-id string?)
(spec/def ::person-id string?)
(spec/def ::task-id string?)
(spec/def ::project-id string?)
(spec/def ::start-time int?)
(spec/def ::end-time (spec/nilable int?))
(spec/def ::description string?)
(spec/def ::billable boolean?)
(spec/def ::tags (spec/coll-of string?))
(spec/def ::created-at int?)
(spec/def ::updated-at int?)
(spec/def ::created-by (spec/nilable string?))

(spec/def ::create-timeslip-request
  (spec/keys :req-un [::person-id ::task-id ::project-id ::start-time]
             :opt-un [::end-time ::description ::billable ::tags ::created-by]))

(spec/def ::update-timeslip-request
  (spec/keys :opt-un [::task-id ::project-id ::end-time ::description ::billable ::tags]))

(spec/def ::start-timer-request
  (spec/keys :req-un [::person-id ::task-id ::project-id]
             :opt-un [::description ::billable ::tags ::created-by]))

(spec/def ::from-date int?)
(spec/def ::to-date int?)
(spec/def ::query-params
  (spec/keys :opt-un [::person-id ::project-id ::task-id ::from-date ::to-date ::billable]))

(spec/def ::timeslip
  (spec/keys :req-un [::timeslip-id ::person-id ::task-id ::project-id
                      ::start-time ::billable ::created-at ::updated-at]
             :opt-un [::end-time ::description ::tags ::created-by]))

;; ---
;; Handlers
;; ---

(defn create-handler
  "Create a new timeslip"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        body (:body-params request)
        timeslip-id (str (java.util.UUID/randomUUID))
        timeslip-data (assoc body :timeslip-id timeslip-id)]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (let [created-timeslip (timeslip/create-timeslip record-store timeslip-data)]
          (created (str "/api/v1/timeslips/" timeslip-id) created-timeslip))))))

(defn get-handler
  "Get a timeslip by ID"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        timeslip-id (get-in request [:path-params :id])]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (if-let [timeslip-data (timeslip/get-timeslip record-store timeslip-id)]
          (response timeslip-data)
          (not-found {:error "Timeslip not found"}))))))

(defn update-handler
  "Update an existing timeslip"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        timeslip-id (get-in request [:path-params :id])
        updates (:body-params request)]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (if-let [updated (timeslip/update-timeslip record-store timeslip-id updates)]
          (response updated)
          (not-found {:error "Timeslip not found"}))))))

(defn delete-handler
  "Delete a timeslip"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        timeslip-id (get-in request [:path-params :id])]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (if (timeslip/delete-timeslip record-store timeslip-id)
          (response {:success true :message "Timeslip deleted"})
          (not-found {:error "Timeslip not found"}))))))

(defn query-handler
  "Query timeslips with filters"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        query-params (:query-params request)]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (let [results (query/query-timeslips record-store query-params)]
          (response results))))))

(defn start-timer-handler
  "Start a new timer"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        body (:body-params request)
        timeslip-id (str (java.util.UUID/randomUUID))
        timer-data (assoc body :timeslip-id timeslip-id)]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (let [timer (timeslip/start-timer record-store timer-data)]
          (created (str "/api/v1/timeslips/" timeslip-id) timer))))))

(defn stop-timer-handler
  "Stop an active timer"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)
        timeslip-id (get-in request [:path-params :id])]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (if-let [stopped (timeslip/stop-timer record-store timeslip-id)]
          (response stopped)
          (not-found {:error "Timer not found"}))))))

(defn active-timers-handler
  "Get all active timers"
  [{:keys [fdb record-metadata]} request]
  (let [org-id (:organization-id request)]
    (store/with-record-store
      fdb record-metadata org-id
      (fn [record-store]
        (let [timers (timeslip/get-active-timers record-store)]
          (response timers))))))

;; ---
;; Routes
;; ---

(defn routes
  "Reitit route configuration for timeslip endpoints"
  [system-config]
  ["/timeslips"
   {:swagger {:tags ["Timeslips"]}}

   [""
    {:post {:summary "Create a new timeslip"
            :description "Create a new time tracking entry"
            :parameters {:body ::create-timeslip-request}
            :responses {201 {:body ::timeslip}}
            :handler (partial create-handler system-config)}

     :get {:summary "Query timeslips"
           :description "Query timeslips with optional filters"
           :parameters {:query ::query-params}
           :responses {200 {:body (spec/coll-of ::timeslip)}}
           :handler (partial query-handler system-config)}}]

   ["/:id"
    {:get {:summary "Get a timeslip by ID"
           :parameters {:path {:id string?}}
           :responses {200 {:body ::timeslip}
                       404 {:body map?}}
           :handler (partial get-handler system-config)}

     :put {:summary "Update a timeslip"
           :parameters {:path {:id string?}
                        :body ::update-timeslip-request}
           :responses {200 {:body ::timeslip}
                       404 {:body map?}}
           :handler (partial update-handler system-config)}

     :delete {:summary "Delete a timeslip"
              :parameters {:path {:id string?}}
              :responses {200 {:body map?}
                          404 {:body map?}}
              :handler (partial delete-handler system-config)}}]])

(defn timer-routes
  "Reitit route configuration for timer endpoints"
  [system-config]
  ["/timers"
   {:swagger {:tags ["Timers"]}}

   ["/start"
    {:post {:summary "Start a new timer"
            :description "Start tracking time without specifying an end time"
            :parameters {:body ::start-timer-request}
            :responses {201 {:body ::timeslip}}
            :handler (partial start-timer-handler system-config)}}]

   ["/:id/stop"
    {:post {:summary "Stop an active timer"
            :description "Stop a running timer by setting its end time to now"
            :parameters {:path {:id string?}}
            :responses {200 {:body ::timeslip}
                        404 {:body map?}}
            :handler (partial stop-timer-handler system-config)}}]

   ["/active"
    {:get {:summary "Get all active timers"
           :description "Retrieve all timers that are currently running (no end time)"
           :responses {200 {:body (spec/coll-of ::timeslip)}}
           :handler (partial active-timers-handler system-config)}}]])
