/*
 *  Copyright (c) 2020, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
 *
 *  WSO2 Inc. licenses this file to you under the Apache License,
 *  Version 2.0 (the "License"); you may not use this file except
 *  in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */
package io.ballerina.stdlib.java.jdbc.nativeimpl;

import io.ballerina.runtime.api.creators.ErrorCreator;
import io.ballerina.runtime.api.types.Type;
import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BError;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.runtime.api.values.BObject;
import io.ballerina.runtime.api.values.BString;
import io.ballerina.stdlib.java.jdbc.Constants;
import io.ballerina.stdlib.sql.datasource.SQLDatasource;
import io.ballerina.stdlib.sql.utils.ErrorGenerator;

import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * This class will include the native method implementation for the JDBC client.
 *
 * @since 0.6.0
 */
public class ClientProcessor {

    private static final String MASK = "****";
    // A ';'-separated value ends only at the next ';', and one in braces may contain ';', with '}}' standing for a
    // literal '}'. Spaces may surround the property name and the '=', as SQL Server trims them. A query-string value
    // ends only at the next '&'.
    private static final Pattern SEMICOLON_PASSWORD_PROPERTY = Pattern.compile(
            "(?i)(;\\s*[^?&;=\\s]*(?:password|pwd)\\s*=\\s*)(?:\\{(?:[^}]|}})*}|[^;]*)");
    private static final Pattern QUERY_PASSWORD_PROPERTY = Pattern.compile(
            "(?i)([?&][^?&;=\\s]*(?:password|pwd)=)[^&]*");
    private static final Pattern USER_INFO = Pattern.compile("(?<=//)[^/?#\\s]*@");
    // Oracle writes the credentials before the '@' that starts the address: jdbc:oracle:thin:user/password@host.
    private static final Pattern ORACLE_CREDENTIALS = Pattern.compile("(?i)(jdbc:oracle:\\w+:)[^@\\s]\\S*@");

    public static Object createClient(BObject client, BMap<BString, Object> clientConfig,
                                      BMap<BString, Object> globalPool) {
        String url = clientConfig.getStringValue(Constants.ClientConfiguration.URL).getValue();
        if (!isJdbcUrlValid(url)) {
            return ErrorGenerator.getSQLApplicationError("Invalid JDBC URL: " + maskCredentials(url));
        }
        BString userVal = clientConfig.getStringValue(Constants.ClientConfiguration.USER);
        String user = userVal == null ? null : userVal.getValue();
        BString passwordVal = clientConfig.getStringValue(Constants.ClientConfiguration.PASSWORD);
        String password = passwordVal == null ? null : passwordVal.getValue();
        BMap options = clientConfig.getMapValue(Constants.ClientConfiguration.OPTIONS);
        BMap properties = null;
        String datasourceName = null;
        String requestGeneratedKeys = Constants.RequestGeneratedKeysValues.ALL;
        Properties poolProperties = null;
        if (options != null) {
            properties = options.getMapValue(Constants.ClientConfiguration.PROPERTIES);
            BString dataSourceNamVal = options.getStringValue(Constants.ClientConfiguration.DATASOURCE_NAME);
            datasourceName = dataSourceNamVal == null ? null : dataSourceNamVal.getValue();
            BString requestGeneratedKeysVal = options.getStringValue(
                    Constants.ClientConfiguration.REQUEST_GENERATED_KEYS);
            requestGeneratedKeys = requestGeneratedKeysVal == null ?
                    Constants.RequestGeneratedKeysValues.ALL : requestGeneratedKeysVal.getValue();
            if (properties != null) {
                for (Object propKey : properties.getKeys()) {
                    if (propKey.toString().toLowerCase(Locale.ENGLISH).matches(Constants.CONNECT_TIMEOUT)) {
                        poolProperties = new Properties();
                        poolProperties.setProperty(Constants.POOL_CONNECTION_TIMEOUT,
                                                   properties.getStringValue((BString) propKey).getValue());
                    }
                }
            }
        }
        BMap connectionPool = clientConfig.getMapValue(Constants.ClientConfiguration.CONNECTION_POOL_OPTIONS);

        SQLDatasource.SQLDatasourceParams sqlDatasourceParams = new SQLDatasource.SQLDatasourceParams()
                .setUrl(url)
                .setUser(user)
                .setPassword(password)
                .setDatasourceName(datasourceName)
                .setOptions(properties)
                .setPoolProperties(poolProperties)
                .setConnectionPool(connectionPool, globalPool);

        boolean executeGKFlag = false;
        boolean batchExecuteGKFlag = false;
        switch (requestGeneratedKeys) {
            case Constants.RequestGeneratedKeysValues.EXECUTE:
                executeGKFlag = true;
                break;
            case Constants.RequestGeneratedKeysValues.BATCH_EXECUTE:
                batchExecuteGKFlag = true;
                break;
            case Constants.RequestGeneratedKeysValues.ALL:
                executeGKFlag = true;
                batchExecuteGKFlag = true;
                break;
            default:
                break;
        }

        Object result = io.ballerina.stdlib.sql.nativeimpl.ClientProcessor.createClient(client, sqlDatasourceParams,
                executeGKFlag, batchExecuteGKFlag);
        if (result instanceof BError error) {
            return maskCredentials(error);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static BError maskCredentials(BError error) {
        String message = error.getErrorMessage().getValue();
        String maskedMessage = maskCredentials(message);
        if (maskedMessage.equals(message)) {
            return error;
        }
        Type errorType = error.getType();
        Object details = error.getDetails();
        return ErrorCreator.createError(errorType.getPackage(), errorType.getName(),
                StringUtils.fromString(maskedMessage), error.getCause(),
                details instanceof BMap ? (BMap<BString, Object>) details : null);
    }

    private static String maskCredentials(String text) {
        // Property values go first so that an '@' inside a password is not taken as the end of a user-info part.
        String masked = SEMICOLON_PASSWORD_PROPERTY.matcher(text).replaceAll("$1" + MASK);
        masked = QUERY_PASSWORD_PROPERTY.matcher(masked).replaceAll("$1" + MASK);
        masked = ORACLE_CREDENTIALS.matcher(masked).replaceAll("$1" + MASK + "@");
        return USER_INFO.matcher(masked).replaceAll(MASK + "@");
    }

    // Unable to perform a complete validation since URL differs based on the database.
    private static boolean isJdbcUrlValid(String jdbcUrl) {
        return !jdbcUrl.isEmpty() && jdbcUrl.trim().startsWith("jdbc:");
    }

    public static Object close(BObject client) {
        return io.ballerina.stdlib.sql.nativeimpl.ClientProcessor.close(client);
    }
}
