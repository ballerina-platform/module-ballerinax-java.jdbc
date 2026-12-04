// Copyright (c) 2020, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
//
// WSO2 Inc. licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied. See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerina/sql;
import ballerina/test;

string jdbcUrl = "jdbc:h2:" + dbPath + "/" + "CONNECT_DB";

@test:BeforeGroups {
    value: ["connection"]
}
isolated function initConnectionDB() {
    initializeDatabase("CONNECT_DB", "connection", "connector-init-test-data.sql");
}

@test:Config {
    groups: ["connection"]
}
function testConnection1() returns error? {
    Client testDB = check new (url = jdbcUrl, user = user, password = password);
    test:assertEquals(testDB.close(), (), "JDBC connection failure.");
}

@test:Config {
    groups: ["connection"]
}
function testConnection2() returns error? {
    Client testDB = check new (jdbcUrl, user, password);
    test:assertEquals(testDB.close(), (), "JDBC connection failure.");
}

@test:Config {
    groups: ["connection"]
}
isolated function testConnectionInvalidUrl() returns error? {
    string invalidUrl = "jdbc:h3:";
    Client|sql:Error dbClient = new (invalidUrl);
    if dbClient !is sql:Error {
        check dbClient.close();
        test:assertFail("Invalid does not throw DatabaseError");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksCredentials() {
    Client|sql:Error dbClient = new ("JDBC:foo://admin:s3cret@host/db?user=admin&Password=s3cret&ssl=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(),
            "Invalid JDBC URL: JDBC:foo://****@host/db?user=admin&Password=****&ssl=true");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksBracedPassword() {
    Client|sql:Error dbClient = new ("JDBC:sqlserver://host;password={s3;cr et}}x};encrypt=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Invalid JDBC URL: JDBC:sqlserver://host;password=****;encrypt=true");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksPasswordAfterSpaces() {
    Client|sql:Error dbClient = new ("JDBC:sqlserver://host; password= {s3;cr et};pwd = s3cret;encrypt=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(),
            "Invalid JDBC URL: JDBC:sqlserver://host; password= ****;pwd = ****;encrypt=true");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksSemicolonPasswordWithSeparators() {
    Client|sql:Error dbClient = new ("JDBC:sqlserver://host;password=al&pha se cret;encrypt=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Invalid JDBC URL: JDBC:sqlserver://host;password=****;encrypt=true");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksQueryPasswordWithSeparators() {
    Client|sql:Error dbClient = new ("JDBC:foo://host/db?password=al;pha se cret&ssl=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Invalid JDBC URL: JDBC:foo://host/db?password=****&ssl=true");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testInvalidUrlErrorMasksOracleCredentials() {
    Client|sql:Error dbClient = new ("JDBC:oracle:thin:scott/tiger@//host:1521/svc");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Invalid JDBC URL: JDBC:oracle:thin:****@//host:1521/svc");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testDriverErrorMasksOracleCredentials() returns error? {
    Client|sql:Error dbClient = new ("jdbc:oracle:thin:scott/tiger@host:1521:sid");
    if dbClient is sql:Error {
        string message = dbClient.message();
        test:assertTrue(message.includes("jdbc:oracle:thin:****@host:1521:sid"), message);
        test:assertFalse(message.includes("tiger"), message);
    } else {
        check dbClient.close();
        test:assertFail("URL with no driver does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testOracleUrlWithoutCredentialsIsUnchanged() {
    Client|sql:Error dbClient = new ("JDBC:oracle:thin:@//host:1521/svc");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Invalid JDBC URL: JDBC:oracle:thin:@//host:1521/svc");
    } else {
        test:assertFail("Invalid URL does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
isolated function testDriverErrorMasksCredentials() returns error? {
    Client|sql:Error dbClient = new ("jdbc:foo://admin:s3cret@host:3306/db;PWD=s3cret;ssl=true");
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(), "Error in SQL connector configuration: Failed to get driver " +
            "instance for jdbcUrl=jdbc:foo://****@host:3306/db;PWD=****;ssl=true Caused by :No suitable driver");
    } else {
        check dbClient.close();
        test:assertFail("URL with no driver does not return an error");
    }
}

@test:Config {
    groups: ["connection"]
}
function testConnectionNoUserPassword() returns error? {
    Client|sql:Error dbClient = new (jdbcUrl);
    if dbClient !is sql:Error {
        check dbClient.close();
        test:assertFail("No username does not throw DatabaseError");
    }
}

@test:Config {
    groups: ["connection"]
}
function testConnectionWithValidDriver() returns error? {
    Client|sql:Error dbClient = new (jdbcUrl, user, password, {datasourceName: "org.h2.jdbcx.JdbcDataSource"});
    if dbClient is sql:Error {
        test:assertFail("Valid driver throws DatabaseError");
    } else {
        check dbClient.close();
    }
}

@test:Config {
    groups: ["connection"]
}
function testConnectionWithInvalidDriver() returns error? {
    Client|sql:Error dbClient = new (jdbcUrl, user, password,
        {datasourceName: "org.h2.jdbcx.JdbcDataSourceInvalid"});
    if dbClient !is sql:Error {
        check dbClient.close();
        test:assertFail("Invalid driver does not throw DatabaseError");
    }
}

@test:Config {
    groups: ["connection"]
}
function testConnectionWithDatasourceOptions() returns error? {
    Options options = {
        datasourceName: "org.h2.jdbcx.JdbcDataSource",
        properties: {"loginTimeout": 5000}
    };
    Client|sql:Error dbClient = new (jdbcUrl, user, password, options);
    if dbClient is sql:Error {
        test:assertFail("Datasource options throws DatabaseError");
    } else {
        check dbClient.close();
    }
}

@test:Config {
    groups: ["connection"]
}
function testConnectionWithDatasourceInvalidProperty() returns error? {
    Options options = {
        datasourceName: "org.h2.jdbcx.JdbcDataSource",
        properties: {"invalidProperty": 109}
    };
    Client|sql:Error dbClient = new (jdbcUrl, user, password, options);
    if dbClient is sql:Error {
        test:assertEquals(dbClient.message(),
        "Error in SQL connector configuration: Property invalidProperty does not exist on target class org.h2.jdbcx.JdbcDataSource");
    } else {
        check dbClient.close();
        test:assertFail("Invalid driver does not throw DatabaseError");
    }
}

@test:Config {
    groups: ["connection"]
}
function testWithConnectionPool() returns error? {
    sql:ConnectionPool connectionPool = {
        maxOpenConnections: 25
    };
    Client dbClient = check new (url = jdbcUrl, user = user,
        password = password, connectionPool = connectionPool);
    error? err = dbClient.close();
    if err is error {
        test:assertFail("DB connection not created properly.");
    } else {
        test:assertEquals(connectionPool.maxConnectionLifeTime, <decimal>2000.5);
        test:assertEquals(connectionPool.minIdleConnections, 5);
    }
}

@test:Config {
    groups: ["connection"]
}
function testWithSharedConnPool() returns error? {
    sql:ConnectionPool connectionPool = {
        maxOpenConnections: 25
    };
    Client dbClient1 = check new (url = jdbcUrl, user = user,
        password = password, connectionPool = connectionPool);
    Client dbClient2 = check new (url = jdbcUrl, user = user,
        password = password, connectionPool = connectionPool);
    Client dbClient3 = check new (url = jdbcUrl, user = user,
        password = password, connectionPool = connectionPool);

    test:assertEquals(dbClient1.close(), (), "JDBC connection failure.");
    test:assertEquals(dbClient2.close(), (), "JDBC connection failure.");
    test:assertEquals(dbClient3.close(), (), "JDBC connection failure.");
}

@test:Config {
    groups: ["connection"]
}
function testWithAllParams() returns error? {
    Options options = {
        datasourceName: "org.h2.jdbcx.JdbcDataSource",
        properties: {"loginTimeout": 5000}
    };
    sql:ConnectionPool connectionPool = {
        maxOpenConnections: 25
    };
    Client dbClient = check new (jdbcUrl, user, password, options, connectionPool);
    test:assertEquals(dbClient.close(), (), "JDBC connection failure.");
}
