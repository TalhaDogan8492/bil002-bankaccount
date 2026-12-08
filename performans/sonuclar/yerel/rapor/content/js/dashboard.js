/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 99.99396572531981, "KoPercent": 0.006034274680183442};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9999396572531981, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "S1 Para yatir (10 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "S2 Ortak hesaba 1 TL yatir"], "isController": false}, {"data": [1.0, 500, 1500, "Hesap B son bakiye"], "isController": false}, {"data": [1.0, 500, 1500, "S1 Hesap ac"], "isController": false}, {"data": [1.0, 500, 1500, "Ortak hesap son bakiye"], "isController": false}, {"data": [0.0, 500, 1500, "Bakiye tutarliligi (kayip guncelleme kontrolu)"], "isController": false}, {"data": [1.0, 500, 1500, "Transfer hesabi B ac (PREMIUM, 10000 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Tum hesaplar (numara benzersizligi, R-1.5)"], "isController": false}, {"data": [1.0, 500, 1500, "S1 Bakiye sorgula"], "isController": false}, {"data": [1.0, 500, 1500, "S3 Transfer A -> B (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "S3 Transfer B -> A (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Hesap A son bakiye"], "isController": false}, {"data": [1.0, 500, 1500, "Ortak yatirma hesabi ac (PREMIUM, 0 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Transfer hesabi A ac (PREMIUM, 10000 TL)"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 16572, 1, 0.006034274680183442, 4.116099444846715, 0, 153, 3.0, 10.0, 14.0, 21.0, 263.56638463006556, 95.95580798416725, 59.3023930533908], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["S1 Para yatir (10 TL)", 6769, 0, 0.0, 2.9853745014034607, 1, 17, 3.0, 4.0, 5.0, 6.0, 113.55096289337718, 42.84442716546165, 26.8352861525364], "isController": false}, {"data": ["S2 Ortak hesaba 1 TL yatir", 1000, 0, 0.0, 10.156, 2, 81, 9.0, 14.0, 16.0, 49.99000000000001, 2309.4688221709007, 860.0516021939953, 543.5370958429561], "isController": false}, {"data": ["Hesap B son bakiye", 1, 0, 0.0, 1.0, 1, 1, 1.0, 1.0, 1.0, 1.0, 1000.0, 372.0703125, 195.3125], "isController": false}, {"data": ["S1 Hesap ac", 50, 0, 0.0, 5.299999999999999, 2, 11, 5.0, 8.899999999999999, 10.0, 11.0, 5.069965524234435, 1.9092579154836746, 1.4299877370208882], "isController": false}, {"data": ["Ortak hesap son bakiye", 1, 0, 0.0, 3.0, 3, 3, 3.0, 3.0, 3.0, 3.0, 333.3333333333333, 123.69791666666666, 65.10416666666667], "isController": false}, {"data": ["Bakiye tutarliligi (kayip guncelleme kontrolu)", 1, 1, 100.0, 153.0, 153, 153, 153.0, 153.0, 153.0, 153.0, 6.5359477124183005, 2.6296977124183005, 0.0], "isController": false}, {"data": ["Transfer hesabi B ac (PREMIUM, 10000 TL)", 1, 0, 0.0, 5.0, 5, 5, 5.0, 5.0, 5.0, 5.0, 200.0, 74.8046875, 55.859375], "isController": false}, {"data": ["Tum hesaplar (numara benzersizligi, R-1.5)", 1, 0, 0.0, 5.0, 5, 5, 5.0, 5.0, 5.0, 5.0, 200.0, 2582.421875, 36.9140625], "isController": false}, {"data": ["S1 Bakiye sorgula", 6745, 0, 0.0, 2.013936249073391, 0, 13, 2.0, 3.0, 3.0, 5.0, 113.76286051610728, 42.86131000695733, 22.2193086945522], "isController": false}, {"data": ["S3 Transfer A -> B (1 TL)", 1000, 0, 0.0, 12.208999999999998, 3, 27, 12.0, 19.0, 21.0, 25.0, 1231.527093596059, 327.1243842364532, 345.1643318965517], "isController": false}, {"data": ["S3 Transfer B -> A (1 TL)", 1000, 0, 0.0, 11.558000000000012, 3, 26, 11.0, 19.0, 22.0, 25.0, 1243.7810945273632, 330.37935323383084, 348.5988028606965], "isController": false}, {"data": ["Hesap A son bakiye", 1, 0, 0.0, 2.0, 2, 2, 2.0, 2.0, 2.0, 2.0, 500.0, 186.03515625, 97.65625], "isController": false}, {"data": ["Ortak yatirma hesabi ac (PREMIUM, 0 TL)", 1, 0, 0.0, 58.0, 58, 58, 58.0, 58.0, 58.0, 58.0, 17.241379310344826, 6.364493534482758, 4.815463362068965], "isController": false}, {"data": ["Transfer hesabi A ac (PREMIUM, 10000 TL)", 1, 0, 0.0, 5.0, 5, 5, 5.0, 5.0, 5.0, 5.0, 200.0, 74.8046875, 55.859375], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["Assertion failed", 1, 100.0, 0.006034274680183442], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 16572, 1, "Assertion failed", 1, "", "", "", "", "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["Bakiye tutarliligi (kayip guncelleme kontrolu)", 1, 1, "Assertion failed", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
