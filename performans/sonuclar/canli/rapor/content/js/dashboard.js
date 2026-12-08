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

    var data = {"OkPercent": 99.99137782376272, "KoPercent": 0.00862217623728229};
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
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9998275564752543, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [0.9998832048586779, 500, 1500, "S1 Para yatir (10 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "S2 Ortak hesaba 1 TL yatir"], "isController": false}, {"data": [1.0, 500, 1500, "Hesap B son bakiye"], "isController": false}, {"data": [1.0, 500, 1500, "S1 Hesap ac"], "isController": false}, {"data": [1.0, 500, 1500, "Ortak hesap son bakiye"], "isController": false}, {"data": [0.0, 500, 1500, "Bakiye tutarliligi (kayip guncelleme kontrolu)"], "isController": false}, {"data": [1.0, 500, 1500, "Transfer hesabi B ac (PREMIUM, 10000 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Tum hesaplar (numara benzersizligi, R-1.5)"], "isController": false}, {"data": [1.0, 500, 1500, "S1 Bakiye sorgula"], "isController": false}, {"data": [1.0, 500, 1500, "S3 Transfer A -> B (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "S3 Transfer B -> A (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Hesap A son bakiye"], "isController": false}, {"data": [0.5, 500, 1500, "Ortak yatirma hesabi ac (PREMIUM, 0 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Transfer hesabi A ac (PREMIUM, 10000 TL)"], "isController": false}]}, function(index, item){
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
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 11598, 1, 0.00862217623728229, 132.0463010863945, 69, 520, 116.0, 181.0, 206.0, 274.0, 153.29306493609485, 119.23947002339443, 39.28510136764958], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["S1 Para yatir (10 TL)", 4281, 0, 0.0, 118.92571829011918, 96, 519, 112.0, 138.0, 157.0, 226.36000000000058, 72.00161461224077, 57.37965370456801, 18.984800727836923], "isController": false}, {"data": ["S2 Ortak hesaba 1 TL yatir", 1000, 0, 0.0, 165.7900000000002, 103, 495, 164.0, 214.69999999999993, 249.0, 283.0, 210.48200378867608, 167.11161137129025, 55.29263576089244], "isController": false}, {"data": ["Hesap B son bakiye", 1, 0, 0.0, 120.0, 120, 120, 120.0, 120.0, 120.0, 120.0, 8.333333333333334, 6.559244791666667, 1.85546875], "isController": false}, {"data": ["S1 Hesap ac", 50, 0, 0.0, 252.86000000000004, 206, 500, 242.5, 301.9, 352.94999999999976, 500.0, 4.977600796416127, 3.9986078272772523, 1.5400424651567943], "isController": false}, {"data": ["Ortak hesap son bakiye", 1, 0, 0.0, 236.0, 236, 236, 236.0, 236.0, 236.0, 236.0, 4.237288135593221, 3.3683130296610173, 0.943458686440678], "isController": false}, {"data": ["Bakiye tutarliligi (kayip guncelleme kontrolu)", 1, 1, 100.0, 69.0, 69, 69, 69.0, 69.0, 69.0, 69.0, 14.492753623188406, 5.8452219202898545, 0.0], "isController": false}, {"data": ["Transfer hesabi B ac (PREMIUM, 10000 TL)", 1, 0, 0.0, 130.0, 130, 130, 130.0, 130.0, 130.0, 130.0, 7.6923076923076925, 6.107271634615384, 2.3587740384615383], "isController": false}, {"data": ["Tum hesaplar (numara benzersizligi, R-1.5)", 1, 0, 0.0, 119.0, 119, 119, 119.0, 119.0, 119.0, 119.0, 8.403361344537815, 190.89745273109244, 1.7807904411764706], "isController": false}, {"data": ["S1 Bakiye sorgula", 4259, 0, 0.0, 117.30147922047415, 95, 487, 110.0, 137.0, 154.0, 223.39999999999964, 72.14853212718741, 57.293105926335315, 16.06432160644407], "isController": false}, {"data": ["S3 Transfer A -> B (1 TL)", 1000, 0, 0.0, 176.27300000000005, 103, 402, 170.0, 230.0, 274.0, 353.0, 118.27321111768184, 80.76859107037257, 36.38287256061502], "isController": false}, {"data": ["S3 Transfer B -> A (1 TL)", 1000, 0, 0.0, 166.5850000000001, 105, 491, 166.0, 200.0, 217.0, 280.49000000000046, 120.04801920768307, 81.98670093037215, 36.92883403361345], "isController": false}, {"data": ["Hesap A son bakiye", 1, 0, 0.0, 114.0, 114, 114, 114.0, 114.0, 114.0, 114.0, 8.771929824561402, 6.887335526315789, 1.953125], "isController": false}, {"data": ["Ortak yatirma hesabi ac (PREMIUM, 0 TL)", 1, 0, 0.0, 520.0, 520, 520, 520.0, 520.0, 520.0, 520.0, 1.9230769230769231, 1.5455979567307692, 0.5896935096153846], "isController": false}, {"data": ["Transfer hesabi A ac (PREMIUM, 10000 TL)", 1, 0, 0.0, 166.0, 166, 166, 166.0, 166.0, 166.0, 166.0, 6.024096385542169, 4.829866340361446, 1.8472326807228914], "isController": false}]}, function(index, item){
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
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["Assertion failed", 1, 100.0, 0.00862217623728229], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 11598, 1, "Assertion failed", 1, "", "", "", "", "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["Bakiye tutarliligi (kayip guncelleme kontrolu)", 1, 1, "Assertion failed", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
