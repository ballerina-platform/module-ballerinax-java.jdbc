/*
 * Copyright (c) 2021, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
 *
 * WSO2 Inc. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.ballerina.stdlib.java.jdbc.compiler;

import io.ballerina.projects.DiagnosticResult;
import io.ballerina.projects.Package;
import io.ballerina.projects.PackageCompilation;
import io.ballerina.projects.ProjectEnvironmentBuilder;
import io.ballerina.projects.directory.BuildProject;
import io.ballerina.projects.environment.Environment;
import io.ballerina.projects.environment.EnvironmentBuilder;
import io.ballerina.tools.diagnostics.Diagnostic;
import io.ballerina.tools.diagnostics.DiagnosticSeverity;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static io.ballerina.stdlib.java.jdbc.compiler.JDBCDiagnosticsCode.SQL_101;
import static io.ballerina.stdlib.java.jdbc.compiler.JDBCDiagnosticsCode.SQL_102;
import static io.ballerina.stdlib.java.jdbc.compiler.JDBCDiagnosticsCode.SQL_103;

/**
 * Tests the custom SQL compiler plugin.
 */
public class CompilerPluginTest {

    private static final Path RESOURCE_DIRECTORY = Paths.get("src", "test", "resources", "diagnostics")
            .toAbsolutePath();
    private static final Path DISTRIBUTION_PATH = Paths.get("../", "target", "ballerina-runtime")
            .toAbsolutePath();

    private static ProjectEnvironmentBuilder getEnvironmentBuilder() {
        Environment environment = EnvironmentBuilder.getBuilder().setBallerinaHome(DISTRIBUTION_PATH).build();
        return ProjectEnvironmentBuilder.getBuilder(environment);
    }

    private Package loadPackage(String path) {
        Path projectDirPath = RESOURCE_DIRECTORY.resolve(path);
        BuildProject project = BuildProject.load(getEnvironmentBuilder(), projectDirPath);
        return project.currentPackage();
    }

    @Test
    public void testSQLConnectionPoolFieldsInNewExpression() {
        Package currentPackage = loadPackage("sample2");
        PackageCompilation compilation = currentPackage.getCompilation();
        DiagnosticResult diagnosticResult = compilation.diagnosticResult();
        List<Diagnostic> diagnosticErrorStream = diagnosticResult.diagnostics().stream()
                .filter(r -> r.diagnosticInfo().severity().equals(DiagnosticSeverity.ERROR))
                .collect(Collectors.toList());
        long availableErrors = diagnosticErrorStream.size();

        Assert.assertEquals(availableErrors, 6);

        for (int i = 0; i < diagnosticErrorStream.size(); i++) {
            switch (i) {
                case 1:
                    // Reported by the sql compiler plugin, whose message text depends on the sql version in use.
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().code(), SQL_101.getCode());
                    break;
                case 0:
                case 2:
                case 5:
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().code(), SQL_101.getCode());
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().messageFormat(),
                            SQL_101.getMessage());
                    break;
                case 3:
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().code(), SQL_102.getCode());
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().messageFormat(),
                            SQL_102.getMessage());
                    break;
                case 4:
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().code(), SQL_103.getCode());
                    Assert.assertEquals(diagnosticErrorStream.get(i).diagnosticInfo().messageFormat(),
                            SQL_103.getMessage());
                    break;
                default:
                    Assert.fail();
            }
        }
    }

    @Test
    public void testSQLConnectionPoolFieldsInNewExpressionWVariables() {
        Package currentPackage = loadPackage("sample3");
        PackageCompilation compilation = currentPackage.getCompilation();
        DiagnosticResult diagnosticResult = compilation.diagnosticResult();
        List<Diagnostic> diagnosticErrorStream = diagnosticResult.diagnostics().stream()
                .filter(r -> r.diagnosticInfo().severity().equals(DiagnosticSeverity.ERROR))
                .collect(Collectors.toList());
        long availableErrors = diagnosticErrorStream.size();

        Assert.assertEquals(availableErrors, 0);
    }

    @Test
    public void testConnectionPoolSpreadFieldNotChecked() {
        Package currentPackage = loadPackage("sample4");
        PackageCompilation compilation = currentPackage.getCompilation();
        DiagnosticResult diagnosticResult = compilation.diagnosticResult();
        List<Diagnostic> diagnosticErrorStream = diagnosticResult.diagnostics().stream()
                .filter(r -> r.diagnosticInfo().severity().equals(DiagnosticSeverity.ERROR))
                .collect(Collectors.toList());
        long availableErrors = diagnosticErrorStream.size();
        Assert.assertEquals(availableErrors, 0);
    }

    @Test
    public void testLiteralValues() {
        Package currentPackage = loadPackage("sample5");
        PackageCompilation compilation = currentPackage.getCompilation();
        DiagnosticResult diagnosticResult = compilation.diagnosticResult();
        List<Diagnostic> errorDiagnosticsList = diagnosticResult.diagnostics().stream()
                .filter(r -> r.diagnosticInfo().severity().equals(DiagnosticSeverity.ERROR))
                .sorted(Comparator.comparingInt(r -> r.location().lineRange().startLine().line()))
                .collect(Collectors.toList());

        JDBCDiagnosticsCode[] expectedCodes = {JDBCDiagnosticsCode.SQL_101, JDBCDiagnosticsCode.SQL_102,
                JDBCDiagnosticsCode.SQL_102, JDBCDiagnosticsCode.SQL_103, JDBCDiagnosticsCode.SQL_103};
        int[] expectedLines = {27, 28, 30, 35, 36};
        Assert.assertEquals(errorDiagnosticsList.size(), expectedCodes.length, errorDiagnosticsList.toString());
        for (int i = 0; i < expectedCodes.length; i++) {
            Diagnostic diagnostic = errorDiagnosticsList.get(i);
            Assert.assertEquals(diagnostic.diagnosticInfo().code(), expectedCodes[i].getCode());
            Assert.assertEquals(diagnostic.diagnosticInfo().messageFormat(), expectedCodes[i].getMessage());
            Assert.assertEquals(diagnostic.location().lineRange().startLine().line() + 1, expectedLines[i]);
        }
    }

    @Test
    public void testConnectionPoolMessages() {
        Assert.assertEquals(JDBCDiagnosticsCode.SQL_101.getMessage(),
                "invalid value: expected value is greater than or equal to one");
        Assert.assertEquals(JDBCDiagnosticsCode.SQL_102.getMessage(),
                "invalid value: expected value is greater than or equal to zero");
        Assert.assertEquals(JDBCDiagnosticsCode.SQL_103.getMessage(),
                "invalid value: expected value is either 0 or greater than or equal to 30");
    }
}
