package messenger.backend.support;

import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseTearDown;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestExecutionListeners;

@SpringBootTest
@Import(TestDatabaseConfig.class)
@TestExecutionListeners(
        value = DbUnitTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS
)
@DatabaseTearDown(
        value = "/datasets/cleanup.xml",
        type = DatabaseOperation.DELETE_ALL
)
public abstract class BaseDatabaseIntegrationTest {
}