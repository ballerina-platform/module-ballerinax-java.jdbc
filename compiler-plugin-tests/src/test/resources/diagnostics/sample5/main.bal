// Copyright (c) 2026, Choreo Labs LLC. (https://choreolabs.com).
//
// Choreo Labs licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
//
//    http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied. See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerina/sql;
import ballerinax/java.jdbc;

int zero = 0;
type PoolDefaults record {| int maxOpenConnections = 0; |};
PoolDefaults poolDefaults = {maxOpenConnections: 5};

public function main() returns error? {
    int maxOpenConnections = 0;
    sql:ConnectionPool pool = {maxOpenConnections: 3};
    jdbc:Client c1 = check new ("url", connectionPool = {maxOpenConnections: 0x0});
    jdbc:Client c2 = check new ("url", connectionPool = {maxOpenConnections: 0x10, minIdleConnections: -0x1});
    jdbc:Client c3 = check new ("url", connectionPool = {maxOpenConnections: 99999999999,
        minIdleConnections: -99999999999});
    jdbc:Client c4 = check new ("url", connectionPool = {maxOpenConnections: zero, minIdleConnections: -zero});
    jdbc:Client c5 = check new ("url", connectionPool = {maxOpenConnections});
    jdbc:Client c6 = check new ("url", connectionPool = {...pool});
    jdbc:Client c7 = check new ("url", connectionPool = {maxConnectionLifeTime: 0});
    jdbc:Client c8 = check new ("url", connectionPool = {maxConnectionLifeTime: 29.9d});
    jdbc:Client c9 = check new ("url", connectionPool = {maxConnectionLifeTime: -0.5});
    jdbc:Client c10 = check new ("url", (), (), {}, {...poolDefaults, maxConnectionLifeTime: 3e1});
    jdbc:Client c11 = check new ("url", connectionPool = {
        maxConnectionLifeTime: 29.999999999999999999999999999999999d});
    jdbc:Client c12 = check new ("url", connectionPool = {maxConnectionLifeTime: -1e-6144d});
    _ = [c1, c2, c3, c4, c5, c6, c7, c8, c9, c10, c11, c12];
}
