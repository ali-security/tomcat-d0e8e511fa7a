/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.tomcat.util.http.fileupload.disk;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;

import org.junit.Assert;
import org.junit.Test;

/*
 * CVE-2023-42794: if an application opens a stream for an uploaded file but
 * never closes it, delete() can fail (on Windows) and the temporary file must
 * still be removed when the DiskFileItem is garbage collected.
 */
public class TestDiskFileItem {

    @Test
    public void testFinalizeDeletesTempFile() throws Exception {
        File repository = new File(System.getProperty("java.io.tmpdir"));
        DiskFileItem item = new DiskFileItem("field", "application/octet-stream", false,
                "upload.bin", 10, repository);

        OutputStream os = item.getOutputStream();
        try {
            os.write(new byte[100]);
        } finally {
            os.close();
        }

        Assert.assertFalse(item.isInMemory());
        File storeLocation = item.getStoreLocation();
        Assert.assertNotNull(storeLocation);
        Assert.assertTrue(storeLocation.exists());

        // Application opens the content but never deletes the item
        InputStream is = item.getInputStream();
        is.close();

        item.finalize();

        Assert.assertFalse(storeLocation.exists());
    }


    @Test
    public void testFinalizeInMemoryItem() throws Exception {
        DiskFileItem item = new DiskFileItem("field", "text/plain", true, null, 1024, null);
        // No output stream created - must not throw
        item.finalize();

        OutputStream os = item.getOutputStream();
        try {
            os.write(new byte[10]);
        } finally {
            os.close();
        }
        Assert.assertTrue(item.isInMemory());
        item.finalize();
        Assert.assertEquals(10, item.getSize());
    }
}
