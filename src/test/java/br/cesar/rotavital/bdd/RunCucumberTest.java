package br.cesar.rotavital.bdd; 

import org.junit.platform.suite.api.ConfigurationParameter; 
import org.junit.platform.suite.api.IncludeEngines; 
import org.junit.platform.suite.api.SelectClasspathResource; 
import org.junit.platform.suite.api.Suite; 

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME; 
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME; 
/** 
 * Faz o mvn test executar os arquivos .feature de 
src/test/resources/features 
 * usando o motor do Cucumber na plataforma do JUnit 5. 
 */ 
@Suite 
@IncludeEngines("cucumber")
@SelectClasspathResource("features") 
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value =  "br.cesar.rotavital.bdd") 
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty") 

public class RunCucumberTest {
    
}