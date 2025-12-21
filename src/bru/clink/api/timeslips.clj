(ns bru.clink.api.timeslips
  "Time tracking API endpoints for timeslips and timers"
  (:require
   [clojure.spec.alpha :as spec]))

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