# 户外骑行记录离线回放

使用 S32 的 RideStats 实际计算路径。原始文件不随包分发。测试在本地运行，没有上传轨迹。使用 JDK、Python 3.10 或更高版本。读取 FIT 需安装 fitdecode，本次验证使用 0.11.0。仅对可信任的公开样本运行转换。临时文件含坐标，用后清理。

| 样本 | 点数 | 记录或参考 | 本次计算 |
| --- | ---: | ---: | ---: |
| [python-fitparse 的 Garmin Edge 810 样本](https://github.com/dtcooper/python-fitparse/blob/master/tests/files/Edge810-Vector-2013-08-16-15-35-10.fit) | 4700 | 码表累计距离之差 41.337 km | 41.376 km |
| [GPX Viewer 的公路骑行合成样本](https://gpxviewer.app/sample-gpx-files/road-ride-60km/) | 2800 | 相邻坐标平面近似求和 64.832 km | 64.527 km |

第一份样本与码表相差约 39 米。第二份有 13 段时间间隔达到 8 秒，软件跳过中断区间。GPX 无设备速度时使用相邻位置估计，输入精度固定为 5 米，时间起点移至零。回放没有连接车辆，未测试手机天线和车载环境。单段偏差不能当作产品精度承诺。

在源码目录运行以下命令，SAMPLE 指向下载的样本，TMP 指向一个新的临时目录。

```bash
python3 tests/route_input.py "$SAMPLE" > "$TMP/ride.tsv"
javac -encoding UTF-8 -d "$TMP" src/{Protocol,DisplayPolicy,RideStats,DashLayout,Cluster}.java tests/RouteReplay.java
java -cp "$TMP" cn.cellfloat.monitor.RouteReplay "$TMP/ride.tsv"
```

样本 SHA-256 按表格顺序如下。

- e278d20809b1fda62f4b60dfe291a4b16f00933ad37e923a99e5a59bb48f6eab
- c9cd88d3d4fe91be3005a2bab1c373c936dd2484d4280751716c99f613d06fdd
