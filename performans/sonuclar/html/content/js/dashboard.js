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

    var data = {"OkPercent": 99.6915365336418, "KoPercent": 0.3084634663582032};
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
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9966261808367072, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "00 Hesap aç (transfer A)"], "isController": false}, {"data": [0.999844985273601, 500, 1500, "01 Para yatır (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "00 Hesap aç (transfer B)"], "isController": false}, {"data": [0.9895833333333334, 500, 1500, "03 Transfer A -> B (1 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "90 Son bakiye (yatırma)"], "isController": false}, {"data": [0.0, 500, 1500, "93 TUTARLILIK: transfer"], "isController": false}, {"data": [0.0, 500, 1500, "00 Hesap aç (yatırma)"], "isController": false}, {"data": [0.975187969924812, 500, 1500, "04 Transfer B -> A (1 TL)"], "isController": false}, {"data": [0.9997666822211853, 500, 1500, "02 Bakiye sorgula"], "isController": false}, {"data": [1.0, 500, 1500, "92 Son bakiye (A)"], "isController": false}, {"data": [0.0, 500, 1500, "91 TUTARLILIK: yatırma"], "isController": false}]}, function(index, item){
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
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 15561, 48, 0.3084634663582032, 116.45479082321192, 98, 2348, 110.0, 130.0, 142.0, 238.0, 158.92355614563652, 148.30869129155388, 31.837044566716028], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["00 Hesap aç (transfer A)", 1, 0, 0.0, 135.0, 135, 135, 135.0, 135.0, 135.0, 135.0, 7.407407407407407, 6.6261574074074066, 1.8663194444444444], "isController": false}, {"data": ["01 Para yatır (1 TL)", 6451, 0, 0.0, 119.15470469694614, 99, 668, 112.0, 134.0, 149.0, 258.0, 107.44324711447177, 94.37938762678837, 22.558884892198666], "isController": false}, {"data": ["00 Hesap aç (transfer B)", 1, 0, 0.0, 151.0, 151, 151, 151.0, 151.0, 151.0, 151.0, 6.622516556291391, 5.911113410596027, 1.6685637417218544], "isController": false}, {"data": ["03 Transfer A -> B (1 TL)", 1344, 14, 1.0416666666666667, 111.69122023809527, 99, 377, 107.0, 120.0, 132.75, 232.19999999999982, 44.80448044804481, 34.58874533286662, 11.41989198919892], "isController": false}, {"data": ["90 Son bakiye (yatırma)", 1, 0, 0.0, 226.0, 226, 226, 226.0, 226.0, 226.0, 226.0, 4.424778761061947, 3.8587181969026547, 0.7432245575221239], "isController": false}, {"data": ["93 TUTARLILIK: transfer", 1, 1, 100.0, 106.0, 106, 106, 106.0, 106.0, 106.0, 106.0, 9.433962264150942, 8.217865566037736, 1.5846108490566038], "isController": false}, {"data": ["00 Hesap aç (yatırma)", 1, 0, 0.0, 1888.0, 1888, 1888, 1888.0, 1888.0, 1888.0, 1888.0, 0.5296610169491526, 0.4701776019597458, 0.13241525423728814], "isController": false}, {"data": ["04 Transfer B -> A (1 TL)", 1330, 32, 2.406015037593985, 111.47593984962388, 100, 2348, 107.0, 117.0, 128.0, 160.3800000000001, 44.973455516856596, 34.77543916748385, 11.46296082998005], "isController": false}, {"data": ["02 Bakiye sorgula", 6429, 0, 0.0, 115.26147145745861, 98, 735, 110.0, 128.0, 139.0, 191.1999999999989, 107.77328885387155, 94.34463362592828, 18.102544612173737], "isController": false}, {"data": ["92 Son bakiye (A)", 1, 0, 0.0, 122.0, 122, 122, 122.0, 122.0, 122.0, 122.0, 8.196721311475411, 7.172131147540984, 1.3767930327868854], "isController": false}, {"data": ["91 TUTARLILIK: yatırma", 1, 1, 100.0, 1466.0, 1466, 1466, 1466.0, 1466.0, 1466.0, 1466.0, 0.6821282401091405, 788.4083496759891, 0.12323605900409278], "isController": false}]}, function(index, item){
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
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["Yatirma tutarliligi: beklenen=7451.0 gercek=5634.0 fark=-1817.0", 1, 2.0833333333333335, 0.0064263222157959], "isController": false}, {"data": ["500/Internal Server Error", 46, 95.83333333333333, 0.2956108219266114], "isController": false}, {"data": ["Transfer tutarliligi: beklenen=200000.0 gercek=200004.0 fark=4.0", 1, 2.0833333333333335, 0.0064263222157959], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 15561, 48, "500/Internal Server Error", 46, "Yatirma tutarliligi: beklenen=7451.0 gercek=5634.0 fark=-1817.0", 1, "Transfer tutarliligi: beklenen=200000.0 gercek=200004.0 fark=4.0", 1, "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["03 Transfer A -> B (1 TL)", 1344, 14, "500/Internal Server Error", 14, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": ["93 TUTARLILIK: transfer", 1, 1, "Transfer tutarliligi: beklenen=200000.0 gercek=200004.0 fark=4.0", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": ["04 Transfer B -> A (1 TL)", 1330, 32, "500/Internal Server Error", 32, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["91 TUTARLILIK: yatırma", 1, 1, "Yatirma tutarliligi: beklenen=7451.0 gercek=5634.0 fark=-1817.0", 1, "", "", "", "", "", "", "", ""], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
