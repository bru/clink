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