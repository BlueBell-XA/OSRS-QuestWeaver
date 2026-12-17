using System.Windows;
using System.Windows.Threading;
using System.IO;

namespace QuestWeaver.Desktop;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        bool smoke = e.Args.Contains("--smoke-test", StringComparer.Ordinal);
        var smokeRoot = smoke ? Path.Combine(Path.GetTempPath(), "QuestWeaver-ui-" + Guid.NewGuid().ToString("N")) : null;
        var window = new MainWindow(smoke, smokeRoot);
        MainWindow = window;
        window.Show();
        if (smokeRoot != null)
        {
            bool preview = e.Args.Contains("--smoke-preview", StringComparer.Ordinal);
            Dispatcher.BeginInvoke(DispatcherPriority.ApplicationIdle, new Action(async () =>
            {
                int result = await window.SmokeAsync(smokeRoot, preview);
                Shutdown(result);
            }));
        }
    }
}
